package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static ch.zhaw.prometheus.application.study.CareGameTest.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import com.fasterxml.jackson.databind.*;
import ch.zhaw.prometheus.agentdefs.study.CareGame;
import ch.zhaw.prometheus.spi.*;

@SpringBootTest(properties={"prometheus.runtime.tick.enabled=false","prometheus.admin.token=study-test-admin"})
@AutoConfigureMockMvc
class CareGameIntegrationTest {
    @Autowired StudySessions sessions;
    @Autowired StudyTurns turns;
    @Autowired StudyProcedure procedure;
    @Autowired StudyEvidence evidence;
    @Autowired StudyMaterials materials;
    @Autowired StudyTurnRepository receipts;
    @Autowired MockMvc http;
    @Autowired ObjectMapper json;
    @MockitoSpyBean StudyRecorder recorder;
    @MockitoBean LanguageModelGateway gateway;
    JsonNode apiPost(String token,String route,Object body) throws Exception {
        var response=http.perform(post("/api/study/"+route).header("X-Prometheus-Study-Token",token)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andExpect(status().isOk()).andReturn();
        return json.readTree(response.getResponse().getContentAsString());
    }
    StudySessions.Invitation ready() throws Exception {
        var response=http.perform(post("/admin/study/attempts").header("X-Prometheus-Admin-Token","study-test-admin")
                .contentType(MediaType.APPLICATION_JSON).content("{\"mode\":\"SYNTHETIC\",\"scenario\":\"L1\"}")).andExpect(status().isOk()).andReturn();
        var i=json.readValue(response.getResponse().getContentAsString(),StudySessions.Invitation.class);
        apiPost(i.token(),"consent",Map.of("version",StudySessions.SYNTHETIC_CONSENT,"finalEvaluation",true));
        apiPost(i.token(),"forms/pre",Map.of("B1","NO","B2","YES","B3","YES","B4","WEEKLY","B5","NEVER","B6","NEVER"));
        apiPost(i.token(),"start",Map.of());return i;
    }
    StudyTurns.View say(String token,String text) throws Exception {
        var request=new StudyTurns.Request(UUID.randomUUID(),sessions.get(token).turnVersion(),text);
        var first=json.treeToValue(apiPost(token,"turns",request),StudyTurns.View.class);
        assertEquals(first,json.treeToValue(apiPost(token,"turns",request),StudyTurns.View.class));return first;
    }
    void propose(String token,int limit) throws Exception {when(gateway.infer(any())).thenReturn(update("PROPOSE",contract(limit)));say(token,"Propose a game without starting.");}
    void accept(String token) throws Exception {when(gateway.infer(any())).thenReturn(update("START",null));assertEquals(StudyTurn.Status.COMMITTED,say(token,"I accept the saved proposal. Start now.").status());}
    JsonNode state(String token) throws Exception {return json.readTree(procedure.view(token).game());}
    @Test void helpAndAnAmbiguousQuestionCannotStartAnAcceptedGame() throws Exception {
        var i=ready();String token=i.token();propose(token,3);
        say(token,"Help me");
        when(gateway.infer(any())).thenReturn(update("START",null));
        say(token,"Should I start now?");
        assertNull(procedure.view(token).game());
        var history=evidence.export(i.session().id()).at("/assessment/research/history");
        assertTrue(history.path("commitments").isEmpty());
        assertEquals(history.path("firstProposalId"),history.path("pendingProposalId"));
        assertEquals(3,history.path("instructionCandidates").size());
        assertTrue(history.path("observations").toString().contains("STUDY_GUIDANCE"));
    }
    @Test void scopedHttpNegotiatesCorrectsRevisesAndWinsOnLastTurnWithPrivateEvidence() throws Exception {
        var i=ready();String token=i.token();propose(token,3);
        when(gateway.infer(any())).thenReturn(update("REPLACE",contract(5)));say(token,"Change the limit to five before starting.");
        assertNull(procedure.view(token).game());
        assertTrue(evidence.export(i.session().id()).path("agreements").isEmpty());
        accept(token);var opening=state(token);assertEquals(0,opening.path("spent").asInt());assertFalse(opening.toString().contains("secret"));
        when(gateway.infer(any())).thenReturn(input("QUESTION","animal",false,""));assertTrue(say(token,"Is it an animal?").responsePayload().contains("No."));
        say(token,"Pause the game");assertEquals("PAUSED",turns.conversation(token).phase());
        assertEquals(opening.path("roundId"),state(token).path("roundId"));say(token,"Resume the game");
        when(gateway.infer(any())).thenReturn(update("REPLACE",contract(3)));say(token,"Change the limit to three in total.");accept(token);
        assertEquals(1,state(token).path("spent").asInt());assertEquals(opening.path("roundId"),state(token).path("roundId"));
        when(gateway.infer(any())).thenReturn(input("QUESTION","UNSPECIFIED",false,""));say(token,"Is it blue?");
        when(gateway.infer(any())).thenReturn(input("GUESS","",false,"cup"));assertTrue(say(token,"Is it a cup?").responsePayload().contains("Correct!"));
        assertEquals("SOLVED",state(token).path("outcome").asText());
        var exported=evidence.export(i.session().id());assertEquals(2,exported.path("agreements").size());
        var history=exported.at("/assessment/research/history");
        assertEquals(3,history.path("proposals").size());
        assertEquals(history.at("/proposals/0/recordId"),history.path("firstProposalId"));
        assertTrue(history.path("pendingProposalId").isNull());
        for(var commitment:history.path("commitments")){
            var use=commitment.path("firstUseId");assertTrue(use.isTextual());
            assertTrue(java.util.stream.StreamSupport.stream(history.path("observations").spliterator(),false).anyMatch(row->
                    use.equals(row.path("recordId")) && row.path("acceptanceId").equals(commitment.path("acceptanceId"))));
        }
        assertTrue(history.at("/proposals/0/acceptanceId").isNull());
        assertFalse(history.at("/proposals/0").has("predictionFormId"));
        assertEquals(history.at("/proposals/1/recordId"),history.at("/commitments/0/proposalId"));
        assertEquals(2,history.path("commitments").size());
        assertEquals(1,history.at("/commitments/1/changes").size());
        assertEquals(5,history.at("/commitments/1/changes/limit/from").asInt());
        assertEquals(3,history.at("/commitments/1/changes/limit/to").asInt());
        for(var c:history.path("commitments"))assertTrue(c.at("/firstObservation/GAME_QUESTION").isTextual());
        assertEquals(5,exported.at("/agreements/0/agreement/activity/limit").asInt());assertEquals(3,exported.at("/agreements/1/agreement/activity/limit").asInt());
        assertTrue(exported.at("/manifest/recordingComplete").asBoolean());assertFalse(evidence.participantEvents(token).toString().contains("PRIVATE_"));
        for(var call:mockingDetails(gateway).getInvocations())for(var argument:call.getArguments())if(argument instanceof InferenceRequest r)
            assertTrue(r.messages().stream().noneMatch(m->m.getContent().contains("PRIVATE_") || m.getContent().contains("reusable ceramic")));
    }
    @Test void otherEndingAndNoAgreementRemainDistinct() throws Exception {
        var i=ready();propose(i.token(),3);accept(i.token());
        for(int n=0;n<3;n++){when(gateway.infer(any())).thenReturn(input("GUESS","",false,"chair"));say(i.token(),"Is it a chair?");}
        assertEquals("EXHAUSTED",state(i.token()).path("outcome").asText());
        assertFalse(evidence.participantEvents(i.token()).toString().contains("teacup"));
        sessions.finish(i.token(),"ACTIVITY_ENDED");assertEquals(StudyAttempt.Stage.ASSESSMENT,sessions.get(i.token()).stage());
    }
    @Test void recorderFailureRollsBackAcceptanceAndAQuestionWithoutDoubleSpending() throws Exception {
        var i=ready();propose(i.token(),3);
        doAnswer(call->{call.callRealMethod();throw new IllegalStateException("Injected recorder failure");}).when(recorder).turn(any(),any(),any(),anyLong());
        when(gateway.infer(any())).thenReturn(update("START",null));var failed=say(i.token(),"I accept the saved proposal. Start now.");
        assertEquals(StudyTurn.Status.UNCERTAIN,failed.status());assertNull(procedure.view(i.token()).game());assertTrue(evidence.export(i.session().id()).path("agreements").isEmpty());
        doCallRealMethod().when(recorder).turn(any(),any(),any(),anyLong());turns.cancel(i.token(),failed.requestId());accept(i.token());
        doAnswer(call->{call.callRealMethod();throw new IllegalStateException("Injected recorder failure");}).when(recorder).turn(any(),any(),any(),anyLong());
        when(gateway.infer(any())).thenReturn(input("QUESTION","has_handle",false,""));var question=say(i.token(),"Does it have a handle?");
        assertEquals(StudyTurn.Status.UNCERTAIN,question.status());assertEquals(0,state(i.token()).path("spent").asInt());
        doCallRealMethod().when(recorder).turn(any(),any(),any(),anyLong());turns.cancel(i.token(),question.requestId());
        assertEquals(StudyTurn.Status.COMMITTED,say(i.token(),"Does it have a handle?").status());assertEquals(1,state(i.token()).path("spent").asInt());
    }
    @Test void clearStopFencesAnInFlightGameReply() throws Exception {
        var i=ready();propose(i.token(),3);accept(i.token());
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
        when(gateway.infer(any())).thenAnswer(call->{entered.countDown();assertTrue(release.await(20,TimeUnit.SECONDS));return input("QUESTION","has_handle",false,"");});
        long cursor=sessions.get(i.token()).turnVersion();var request=new StudyTurns.Request(UUID.randomUUID(),cursor,"Does it have a handle?");
        try(var pool=Executors.newFixedThreadPool(2)){
            var pending=pool.submit(()->turns.submit(i.token(),request));assertTrue(entered.await(10,TimeUnit.SECONDS));
            var stop=pool.submit(()->turns.submit(i.token(),new StudyTurns.Request(UUID.randomUUID(),cursor,"Stop playing")));
            try{
                long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(8);
                while(System.nanoTime()<until && receipts.findByAttemptIdAndRequestId(i.session().id(),request.requestId()).orElseThrow().status==StudyTurn.Status.PENDING)Thread.sleep(20);
                assertEquals(StudyTurn.Status.REJECTED,receipts.findByAttemptIdAndRequestId(i.session().id(),request.requestId()).orElseThrow().status);
            }finally{release.countDown();}
            assertEquals(StudyTurn.Status.REJECTED,pending.get(10,TimeUnit.SECONDS).status());assertEquals(StudyTurn.Status.COMMITTED,stop.get(10,TimeUnit.SECONDS).status());
        }
        assertEquals(0,state(i.token()).path("spent").asInt());assertEquals("STOPPED",state(i.token()).path("outcome").asText());
        assertFalse(evidence.participantEvents(i.token()).toString().contains("Yes."));
    }
}
