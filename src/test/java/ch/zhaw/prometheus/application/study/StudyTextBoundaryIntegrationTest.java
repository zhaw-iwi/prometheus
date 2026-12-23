package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import ch.zhaw.prometheus.repositories.AgentRepository;
import ch.zhaw.prometheus.spi.LanguageModelGateway;

@SpringBootTest(properties={"prometheus.runtime.tick.enabled=false","prometheus.live.enabled=true","prometheus.study.dedicated-web=false"})
@AutoConfigureMockMvc
class StudyTextBoundaryIntegrationTest {
    @Autowired StudySessions sessions;
    @Autowired StudyTurns turns;
    @Autowired StudyEvidence evidence;
    @Autowired StudyAttemptRepository attempts;
    @Autowired AgentRepository agents;
    @Autowired MockMvc http;
    @MockitoBean LanguageModelGateway gateway;
    Map<String,String> answers(List<StudyMaterials.Item> fields){
        var result=new LinkedHashMap<String,String>();
        for(var f:fields)result.put(f.id(),f.kind().equals("choice")?"SKIP":f.kind().equals("rating7")?"SKIP":"PRIVATE_MARKER");return result;
    }
    StudySessions.Invitation ready(String level){
        var i=sessions.invite(StudyAttempt.Mode.SYNTHETIC,level,null);sessions.consent(i.token(),StudySessions.SYNTHETIC_CONSENT,true,false);
        sessions.form(i.token(),"pre",answers(sessions.page(i.token()).fields()));sessions.start(i.token());return i;
    }
    @Test void everyLevelStaysPrivateAndTextOnlyWithGeneralLiveEnabled() throws Exception {
        for(String level:List.of("L1","L2","L3")){
            var i=ready(level);UUID id=attempts.findById(i.session().id()).orElseThrow().agentId;
            var page=http.perform(get("/api/study/page").header("X-Prometheus-Study-Token",i.token()))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.session.scenario").value(level))
                    .andExpect(jsonPath("$.fields").isEmpty()).andReturn().getResponse().getContentAsString();
            assertEquals(!level.equals("L1"),page.contains("one hand"));
            assertEquals(level.equals("L3"),page.contains("see Valerian move"));
            for(String hidden:List.of("PRIVATE_MARKER","arenaCriteria","Plays as agreed","\"G1\"","\"B4\""))
                assertFalse(page.contains(hidden),hidden);
            assertFalse(agents.findById(id).orElseThrow().getInteractionProfile().isExternalRealtimeSpeech());
            for(String path:List.of("/demo/agents/"+id+"/live/capabilities","/demo/agents/"+id+"/transcription/capabilities",
                    "/demo/agents/"+id+"/behaviours/latest/speech","/agent/"+id+"/eventhistory"))http.perform(get(path)).andExpect(status().isNotFound());
            for(String path:List.of("/demo/agents/"+id+"/live/sessions","/demo/agents/"+id+"/transcription/session",
                    "/demo/agents/"+id+"/behaviours/"+UUID.randomUUID()+"/speech","/demo/talktome/agents/"+id+"/speech",
                    "/demo/agents/"+id+"/acknowledge"))http.perform(post(path).contentType("application/json").content("{}"))
                            .andExpect(status().isNotFound());
        }
        verifyNoInteractions(gateway);
    }
    @Test void delayedEvidenceCanFinishUploadingAfterPostButNotAfterWithdrawal(){
        var i=ready("L3");var token=i.token();
        var receipt=turns.submit(token,new StudyTurns.Request(UUID.randomUUID(),0,"Show me a nod"));
        assertEquals(StudyTurn.Status.COMMITTED,receipt.status());
        Instant now=Instant.now();var movement=new StudyEvidence.Movement(receipt.responseEventId(),"RENDERED","ACKNOWLEDGE","valerian-movement-v1",now.minusMillis(300).toString(),now.toString(),4,1366,768);
        var display=new StudyEvidence.Display(receipt.responseEventId(),now.toString(),"DISPLAY");
        sessions.finish(token,"NO_AGREEMENT");sessions.form(token,"readiness",answers(sessions.page(token).fields()));
        sessions.form(token,"post",answers(sessions.page(token).fields()));var locked=sessions.get(token);
        evidence.movement(token,movement);evidence.movement(token,movement);evidence.display(token,display);
        assertEquals(locked,sessions.get(token));
        var rows=evidence.export(i.session().id()).path("records");int movements=0;for(var row:rows)if(row.path("kind").asText().equals("MOVEMENT"))movements++;
        assertEquals(1,movements);sessions.withdraw(token);
        assertThrows(ResponseStatusException.class,()->evidence.movement(token,movement));assertThrows(ResponseStatusException.class,()->evidence.display(token,display));
    }
}
