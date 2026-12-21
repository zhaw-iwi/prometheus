package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import com.fasterxml.jackson.databind.*;
import ch.zhaw.prometheus.spi.LanguageModelGateway;

@SpringBootTest(properties={"prometheus.runtime.tick.enabled=false"})
class StudyResearchIntegrationTest {
    @Autowired StudySessions sessions;
    @Autowired StudyTurns turns;
    @Autowired StudyProcedure procedure;
    @Autowired StudyEvidence evidence;
    @Autowired StudyOperations operations;
    @Autowired StudyErasure erasure;
    @Autowired StudyRecordRepository records;
    @Autowired ObjectMapper json;
    @MockitoBean LanguageModelGateway gateway;
    Map<String,String> answers(List<StudyMaterials.Item> fields){var result=new HashMap<String,String>();
        for(var f:fields)result.put(f.id(),f.kind().equals("choice")?"SKIP":f.kind().equals("rating7")?"4":"PRIVATE_RESEARCH_MARKER");return result;}
    StudyTurns.View say(String token,String text){return turns.submit(token,new StudyTurns.Request(UUID.randomUUID(),sessions.get(token).turnVersion(),text,"TYPED"));}
    @Test void actualRecordedSignRehearsalFreezesReplaysExportsAndErasesAsOneScopedObservation() throws Exception {
        var i=sessions.invite(StudyAttempt.Mode.SYNTHETIC,"L3",null);String token=i.token();sessions.consent(token,StudySessions.SYNTHETIC_CONSENT);
        for(String form:List.of("pre","intention","private"))sessions.form(token,form,answers(sessions.page(token).fields()));
        var contract=CareGameTest.contract(3);contract.getAsJsonObject("activity").addProperty("clueSign","THUMBS_UP");contract.getAsJsonObject("activity").addProperty("acknowledgement","ACKNOWLEDGE");
        when(gateway.infer(any())).thenReturn(CareGameTest.update("PROPOSE",contract));say(token,"Propose a game without starting.");
        procedure.predict(token,Map.of("revision",procedure.view(token).revision(),"prediction","PRIVATE_RESEARCH_MARKER"));
        when(gateway.infer(any())).thenReturn(CareGameTest.update("START",null));say(token,"I accept the saved proposal. Start now.");
        var scope=json.readTree(procedure.view(token).signScope());
        turns.vision(token,new StudyTurns.VisionRequest(UUID.randomUUID(),procedure.view(token).sceneVersion(),1,"neutral",.9,Instant.now().toString(),false,2,scope.path("context").asText()));
        scope=json.readTree(procedure.view(token).signScope());
        var clue=turns.sign(token,new StudyTurns.SignRequest(UUID.randomUUID(),sessions.get(token).turnVersion(),UUID.randomUUID(),"THUMBS_UP","CLUE",scope.path("revision").asText(),UUID.fromString(scope.path("round").asText()),UUID.fromString(scope.path("captureId").asText()),Instant.now().toString(),.9,3));
        assertEquals(StudyTurn.Status.COMMITTED,clue.status());Instant now=Instant.now();
        evidence.display(token,new StudyEvidence.Display(clue.responseEventId(),now.toString(),"DISPLAY"));
        evidence.movement(token,new StudyEvidence.Movement(clue.responseEventId(),"RENDERED","ACKNOWLEDGE","valerian-movement-v1",now.minusMillis(300).toString(),now.toString(),4,1366,768));
        sessions.finish(token,"ACTIVITY_ENDED");var readiness=answers(sessions.page(token).fields());readiness.put("l3.readiness","READY");sessions.form(token,"readiness",readiness);
        sessions.form(token,"post",answers(sessions.page(token).fields()));var locked=sessions.get(token);
        evidence.client(token,new StudyEvidence.ClientEvent(UUID.randomUUID(),"PROMPT_EXPOSURE",now.toString(),"TASK_L3"));
        var exported=evidence.export(i.session().id());var research=exported.at("/assessment/research");
        assertEquals("SUCCESS",research.at("/primary/outcome").asText());assertEquals("READY",research.path("readiness").asText());
        for(String term:List.of("clues","clueSign","clueCost","acknowledgement"))
            assertEquals("FULFILLED",research.at("/fidelity/rehearsal/0/checks/"+term+"/status").asText(),term);
        assertEquals(research,StudyReplay.replay(exported));assertTrue(exported.at("/manifest/recordingComplete").asBoolean());
        var metadata=exported.path("records").get(0).path("data");assertEquals("TEXT",metadata.path("dialogueChannel").asText());
        assertEquals("L3",metadata.at("/assignedScenario/id").asText());assertEquals(64,metadata.path("materialsSha256").asText().length());
        assertTrue(exported.path("answers").toString().contains("PRIVATE_RESEARCH_MARKER"));
        for(String id:List.of("intention.status","pre.robot","pre.chatbot","l3.priorities","l3.changes","l3.preference"))
            assertTrue(exported.path("answers").toString().contains(id),id);
        assertFalse(evidence.participantEvents(token).toString().contains("PRIVATE_RESEARCH_MARKER"));assertFalse(turns.conversation(token).toString().contains("PRIVATE_RESEARCH_MARKER"));
        for(var call:mockingDetails(gateway).getInvocations())assertFalse(Arrays.toString(call.getArguments()).contains("PRIVATE_RESEARCH_MARKER"));
        var dataset=operations.dataset(StudyAttempt.Mode.SYNTHETIC);assertEquals("hri-dataset-v3",dataset.path("schema").asText());
        assertFalse(dataset.toString().contains(token));
        assertEquals("hri-replay-v3",research.path("schema").asText());
        assertEquals("SKIP",research.path("initialPreference").asText());
        assertEquals("SKIP",research.path("finalPreference").asText());
        var replayFile=java.nio.file.Path.of("target/experimentv2/research-db-dataset.json");java.nio.file.Files.createDirectories(replayFile.getParent());
        json.writerWithDefaultPrettyPrinter().writeValue(replayFile.toFile(),dataset);
        String csv=StudyOperations.csv(dataset);assertTrue(csv.contains("primary_outcome"));assertFalse(csv.contains("workflow_condition"));assertTrue(csv.contains("SUCCESS"));
        assertEquals(locked,sessions.get(token));erasure.session(i.session().id());assertTrue(records.findByAttemptIdOrderByRecordedAt(i.session().id()).isEmpty());
        assertThrows(ResponseStatusException.class,()->evidence.display(token,new StudyEvidence.Display(clue.responseEventId(),now.toString())));
        assertThrows(ResponseStatusException.class,()->evidence.export(i.session().id()));
    }
}
