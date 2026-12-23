package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ch.zhaw.prometheus.spi.LanguageModelGateway;

@SpringBootTest(properties={"prometheus.runtime.tick.enabled=false"})
@AutoConfigureMockMvc
class StudyV3ProcedureIntegrationTest {
    @Autowired StudySessions sessions;
    @Autowired StudyTurns turns;
    @Autowired StudyProcedure procedure;
    @Autowired StudyArenaAccess arena;
    @Autowired StudyMaterials materials;
    @Autowired StudyEvidence evidence;
    @Autowired StudyRecordRepository records;
    @Autowired StudyAttemptRepository attempts;
    @Autowired MockMvc http;
    @Autowired ObjectMapper json;
    @MockitoBean LanguageModelGateway gateway;
    StudySessions.Invitation prepared(){
        var i=sessions.invite(StudyAttempt.Mode.SYNTHETIC,"L1",null);
        sessions.consent(i.token(),StudySessions.SYNTHETIC_CONSENT,true,false);
        sessions.form(i.token(),"pre",answers(materials.manifest().pre()));

        sessions.start(i.token());return i;
    }
    Map<String,String> answers(List<StudyMaterials.Item> fields){
        var answers=new LinkedHashMap<String,String>();for(var f:fields)answers.put(f.id(),f.kind().equals("choice")?"SKIP":f.kind().equals("rating7")?"SKIP":"PRIVATE_RESPONSE_MARKER");return answers;
    }
    void finish(StudySessions.Invitation i){
        sessions.finish(i.token(),"UNRESOLVED");
        sessions.form(i.token(),"readiness",answers(sessions.page(i.token()).fields()));
    }
    @Test void noAgreementCanCompleteWithoutArenaAndWithdrawalFencesFollowOn() throws Exception {
        var i=prepared();String token=i.token();
        http.perform(get("/api/study/arena/eligibility").header("X-Prometheus-Study-Token",token)).andExpect(status().isConflict());
        assertThrows(ResponseStatusException.class,()->sessions.form(token,"post",answers(materials.manifest().post())));
        finish(i);var before=sessions.get(token);assertNotNull(before.primaryFreezeId());assertNull(before.postLockId());
        assertThrows(ResponseStatusException.class,()->arena.eligibility(token));
        var post=answers(materials.manifest().post());
        post.put("U1","8");assertThrows(ResponseStatusException.class,()->sessions.form(token,"post",post));
        post.put("U1","NOT_APPLICABLE");assertThrows(ResponseStatusException.class,()->sessions.form(token,"post",post));
        post.put("U1","SKIP");post.put("O1","");post.put("O2","");
        var complete=sessions.form(token,"post",post);
        assertEquals(StudyAttempt.Stage.COMPLETE,complete.stage());assertNotNull(complete.postLockId());assertNotNull(complete.postLockedAt());
        assertEquals(complete,sessions.form(token,"post",post));assertFalse(arena.eligibility(token).eligible());
        post.put("E1","6");assertThrows(ResponseStatusException.class,()->sessions.form(token,"post",post));
        var freeze=records.findByIdIs(complete.primaryFreezeId()).orElseThrow();
        assertTrue(json.readTree(freeze.payload).at("/configuration/accepted").isNull());
        assertEquals(1,records.countByAttemptIdAndKind(i.session().id(),"PRIMARY_FREEZE"));
        assertThrows(ResponseStatusException.class,()->turns.submit(token,new StudyTurns.Request(UUID.randomUUID(),0,"Start")));
        sessions.withdraw(token);assertThrows(ResponseStatusException.class,()->arena.eligibility(token));
        assertEquals(freeze.payload,records.findByIdIs(complete.primaryFreezeId()).orElseThrow().payload);
        verifyNoInteractions(gateway);
    }
    @Test void acceptedSnapshotAndNewerDraftAreFrozenWhilePrivateMarkersNeverReachAgent() throws Exception {
        var i=prepared();String token=i.token();
        String proposal="""
          {"operation":"PROPOSE","agreement":{"goal":"Greeting","humanRole":"Read","agentRole":"Write",
          "success":"Guess correctly","dialogueLimit":4,"questions":[],"checks":[],"reactions":null,
          "activity":{"kind":"CARE_GAME","secretOwner":"ROBOT","limit":3,"clues":true,"clueCost":0,"clueSign":null,"acknowledgement":null,"revealAtEnd":false}},"reply":{"speech":"Review this greeting."}}
          """;
        when(gateway.infer(any())).thenReturn(proposal);
        assertEquals(StudyTurn.Status.COMMITTED,turns.submit(token,new StudyTurns.Request(UUID.randomUUID(),0,"Propose a greeting.")).status());
        String firstRevision=procedure.view(token).revision();
        when(gateway.infer(any())).thenReturn("{\"operation\":\"START\",\"agreement\":null,\"reply\":{\"speech\":\"Hello.\"}}");
        assertEquals(StudyTurn.Status.COMMITTED,turns.submit(token,new StudyTurns.Request(UUID.randomUUID(),1,"I accept the proposal. Start now.")).status());
        var accepted=evidence.export(i.session().id()).path("agreements").get(0).deepCopy();
        when(gateway.infer(any())).thenReturn(proposal.replace("PROPOSE","REPLACE").replace("Greeting","Changed game"));
        turns.submit(token,new StudyTurns.Request(UUID.randomUUID(),2,"Change the rules. Do not start."));
        assertNotEquals(firstRevision,procedure.view(token).revision());
        finish(i);var freezeId=sessions.get(token).primaryFreezeId();var freeze=json.readTree(records.findByIdIs(freezeId).orElseThrow().payload);
        assertEquals(procedure.view(token).revision(),freeze.at("/configuration/draftRevision").asText());
        assertEquals(accepted,freeze.at("/configuration/accepted"));assertTrue(freeze.at("/configuration/newerDraft").asBoolean());
        assertFalse(evidence.participantEvents(token).toString().contains("PRIVATE_"));
        assertFalse(turns.conversation(token).toString().contains("PRIVATE_"));
        for(var call:mockingDetails(gateway).getInvocations())assertFalse(Arrays.toString(call.getArguments()).contains("PRIVATE_"));
        sessions.form(token,"post",answers(materials.manifest().post()));assertTrue(arena.eligibility(token).eligible());
        assertEquals(freezeId,arena.eligibility(token).primaryFreezeId());
        sessions.revoke(i.session().id());assertThrows(ResponseStatusException.class,()->arena.eligibility(token));
    }
    @Test void briefingIsIdempotentAndConsentCannotBeChangedByRetry(){
        var i=sessions.invite(StudyAttempt.Mode.SYNTHETIC,"L3",null);String token=i.token();
        assertNull(sessions.page(token).session().scenario());
        assertThrows(ResponseStatusException.class,()->sessions.consent(token,StudySessions.SYNTHETIC_CONSENT,false,true));
        assertThrows(ResponseStatusException.class,()->sessions.consent(token,"synthetic-test-v1",true,false));
        var view=sessions.consent(token,StudySessions.SYNTHETIC_CONSENT,true,true);
        assertTrue(view.finalEvaluation() && view.compareFirst());
        assertEquals(view,sessions.consent(token,StudySessions.SYNTHETIC_CONSENT,true,true));
        assertThrows(ResponseStatusException.class,()->sessions.consent(token,StudySessions.SYNTHETIC_CONSENT,true,false));
        assertThrows(ResponseStatusException.class,()->sessions.start(token));
        var pre=answers(materials.manifest().pre());pre.put("B2","YES");pre.put("B3","YES");
        sessions.form(token,"pre",pre);
        assertEquals(StudyAttempt.Stage.BRIEFING,sessions.get(token).stage());
        assertTrue(sessions.page(token).task().contains("move"));
        assertNull(sessions.get(token).interactionStartedAt());
        var started=sessions.start(token);
        assertEquals(started,sessions.start(token));
        assertNotNull(started.interactionStartedAt());
    }
    @Test void withdrawnPreparationCannotProvisionOrExposeAnotherInvitation(){
        var i=sessions.invite(StudyAttempt.Mode.SYNTHETIC,"L2",null);
        sessions.withdraw(i.token());assertThrows(ResponseStatusException.class,()->sessions.consent(i.token(),StudySessions.SYNTHETIC_CONSENT,true,false));
        assertNull(attempts.findById(i.session().id()).orElseThrow().agentId);
        assertThrows(ResponseStatusException.class,()->arena.eligibility("x".repeat(43)));
    }
}
