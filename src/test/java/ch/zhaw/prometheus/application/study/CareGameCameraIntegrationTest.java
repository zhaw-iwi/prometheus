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
import org.springframework.test.context.bean.override.mockito.*;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.*;
import ch.zhaw.prometheus.spi.LanguageModelGateway;

@SpringBootTest(properties={"prometheus.runtime.tick.enabled=false","prometheus.admin.token=study-test-admin"})
@AutoConfigureMockMvc
class CareGameCameraIntegrationTest {
    @Autowired StudySessions sessions;
    @Autowired StudyProcedure procedure;
    @Autowired StudyEvidence evidence;
    @Autowired StudyTurns turns;
    @Autowired MockMvc http;
    @Autowired ObjectMapper json;
    @MockitoBean LanguageModelGateway gateway;
    @MockitoSpyBean StudyRecorder recorder;
    JsonNode postApi(String token,String path,Object body) throws Exception {
        var r=http.perform(post("/api/study/"+path).header("X-Prometheus-Study-Token",token).contentType("application/json").content(json.writeValueAsString(body)))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();return r.isBlank()?null:json.readTree(r);
    }
    StudySessions.Invitation ready(String level) throws Exception {
        var i=sessions.invite(StudyAttempt.Mode.SYNTHETIC,level,null);
        postApi(i.token(),"consent",Map.of("version",StudySessions.SYNTHETIC_CONSENT,"finalEvaluation",true));
        postApi(i.token(),"forms/pre",Map.of("B1","NO","B2","YES","B3","YES","B4","WEEKLY","B5","NEVER","B6","NEVER"));
        postApi(i.token(),"start",Map.of());return i;
    }
    JsonNode say(String token,String text) throws Exception {return postApi(token,"turns",new StudyTurns.Request(UUID.randomUUID(),sessions.get(token).turnVersion(),text));}
    void start(String token) throws Exception {
        var c=CareGameTest.contract(3);c.getAsJsonObject("activity").addProperty("clueSign","THUMBS_UP");c.getAsJsonObject("activity").addProperty("acknowledgement","ACKNOWLEDGE");
        when(gateway.infer(any())).thenReturn(CareGameTest.update("PROPOSE",c));say(token,"Propose a game without starting.");
        when(gateway.infer(any())).thenReturn(CareGameTest.update("START",null));say(token,"I accept the saved proposal. Start now.");
    }
    JsonNode game(String token) throws Exception {return json.readTree(procedure.view(token).game());}
    JsonNode release(String token) throws Exception {
        var activity=procedure.view(token);var scope=json.readTree(activity.signScope());
        postApi(token,"vision",new StudyTurns.VisionRequest(UUID.randomUUID(),activity.sceneVersion(),1,"neutral",.9,Instant.now().toString(),false,2,scope.path("context").asText()));
        return json.readTree(procedure.view(token).signScope());
    }
    StudyTurns.SignRequest sign(String token,JsonNode scope){return new StudyTurns.SignRequest(UUID.randomUUID(),sessions.get(token).turnVersion(),UUID.randomUUID(),"THUMBS_UP",scope.path("mode").asText(),scope.path("revision").asText(),scope.hasNonNull("round")?UUID.fromString(scope.path("round").asText()):null,UUID.fromString(scope.path("captureId").asText()),Instant.now().toString(),.9,3);}
    @Test void cameraContributionIsAtomicIdempotentAndItsMovementReportIsScoped() throws Exception {
        var i=ready("L3");String token=i.token();start(token);var round=game(token).path("roundId");var request=sign(token,release(token));
        var receipt=postApi(token,"sign",request);assertEquals("COMMITTED",receipt.path("status").asText());assertTrue(receipt.path("responsePayload").asText().contains("ACKNOWLEDGE"));
        assertEquals(receipt,postApi(token,"sign",request));assertEquals(1,game(token).path("cluesUsed").asInt());assertEquals(round,game(token).path("roundId"));
        var held=new StudyTurns.SignRequest(UUID.randomUUID(),sessions.get(token).turnVersion(),UUID.randomUUID(),request.sign(),request.mode(),request.revision(),request.round(),request.captureId(),Instant.now().toString(),.9,3);
        http.perform(post("/api/study/sign").header("X-Prometheus-Study-Token",token).contentType("application/json").content(json.writeValueAsString(held))).andExpect(status().isConflict());
        UUID event=UUID.fromString(receipt.path("responseEventId").asText());Instant now=Instant.now();
        var report=new StudyEvidence.Movement(event,"RENDERED","ACKNOWLEDGE","valerian-movement-v1",now.minusMillis(300).toString(),now.toString(),4,1366,768);
        postApi(token,"movement",report);postApi(token,"movement",report);
        var research=evidence.export(i.session().id()).at("/assessment/research/history");
        var signed=java.util.stream.StreamSupport.stream(research.path("observations").spliterator(),false)
                .filter(row->row.path("operations").toString().contains("SIGN_CLUE")).findFirst().orElseThrow();
        assertEquals(1,signed.path("receiptIds").size());
        assertEquals(research.at("/commitments/0/acceptanceId"),signed.path("acceptanceId"));
        var foreign=ready("L3");http.perform(post("/api/study/movement").header("X-Prometheus-Study-Token",foreign.token()).contentType("application/json").content(json.writeValueAsString(report))).andExpect(status().isNotFound());
        postApi(token,"sign",sign(token,release(token)));assertEquals(2,game(token).path("cluesUsed").asInt());
        say(token,"Continue typing");assertNull(procedure.view(token).signScope());assertEquals(round,game(token).path("roundId"));
        assertTrue(evidence.export(i.session().id()).at("/manifest/recordingComplete").asBoolean());
    }
    @Test void failedRecorderCannotSpendAClueOrConsumeTheReleasedEdge() throws Exception {
        var i=ready("L2");start(i.token());var scope=release(i.token());var request=sign(i.token(),scope);
        doThrow(new IllegalStateException("Injected recorder failure")).when(recorder).turn(any(),any(),any(),anyLong());
        assertNotEquals("COMMITTED",postApi(i.token(),"sign",request).path("status").asText());
        assertEquals(0,game(i.token()).path("cluesUsed").asInt());
        assertEquals(scope.path("captureId"),json.readTree(procedure.view(i.token()).signScope()).path("captureId"));
        reset(recorder);turns.cancel(i.token(),request.requestId());postApi(i.token(),"sign",sign(i.token(),scope));assertEquals(1,game(i.token()).path("cluesUsed").asInt());
    }
    @Test void levelOneCameraIsOffDuringPlayAndWithdrawalFencesCallbacks() throws Exception {
        var i=ready("L1");postApi(i.token(),"sign",sign(i.token(),release(i.token())));assertNull(procedure.view(i.token()).game());
        start(i.token());assertNull(procedure.view(i.token()).signScope());
        http.perform(post("/api/study/vision").header("X-Prometheus-Study-Token",i.token()).contentType("application/json")
                .content(json.writeValueAsString(new StudyTurns.VisionRequest(UUID.randomUUID(),procedure.view(i.token()).sceneVersion(),1,null,null,Instant.now().toString(),false,2,null)))).andExpect(status().isConflict());
        sessions.withdraw(i.token());http.perform(post("/api/study/movement").header("X-Prometheus-Study-Token",i.token()).contentType("application/json").content("{}"))
                .andExpect(status().isConflict());
    }
}
