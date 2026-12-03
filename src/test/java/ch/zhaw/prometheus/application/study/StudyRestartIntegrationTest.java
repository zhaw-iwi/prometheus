package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import ch.zhaw.prometheus.PrometheusApplication;

/** Two independent application contexts using the runner's owned MySQL schema. */
class StudyRestartIntegrationTest {
    @Test void cameraCohortsRetainHistoricalMaterialsAndHalfIssuedWorkflowBlockOnRestart() {
        var versions=List.of("hri-text-v7",StudyMaterials.REDESIGN,StudyMaterials.WORKFLOW_COMPARISON);
        var issued=new ArrayList<StudySessions.Invitation>();
        var cohort=UUID.randomUUID();
        try(var first=new SpringApplicationBuilder(PrometheusApplication.class).web(WebApplicationType.NONE).run()) {
            if(!StudyMaterials.released(first.getBean(StudyMaterials.class).manifest().version()))return;
            for(String version:versions){
                UUID id=version.equals(StudyMaterials.WORKFLOW_COMPARISON)?cohort:UUID.randomUUID();
                first.getBean(StudyCohorts.class).create(id,new StudyCohorts.Definition(StudyAttempt.Mode.SYNTHETIC,"Restart fixture",List.of("signs"),version));
                issued.add(first.getBean(StudyOperations.class).provision(new StudyOperations.BatchRequest(UUID.randomUUID(),StudyAttempt.Mode.SYNTHETIC,1,id)).invitations().getFirst());
            }
        }
        try(var second=new SpringApplicationBuilder(PrometheusApplication.class).web(WebApplicationType.NONE).run()){
            for(var invitation:issued){
                var view=second.getBean(StudySessions.class).page(invitation.token()).session();
                assertEquals(invitation.session().id(),view.id());assertEquals(invitation.session().workflowCondition(),view.workflowCondition());
                var manifest=second.getBean(StudyEvidence.class).export(view.id()).path("manifest");
                assertEquals(view.materialsVersion(),manifest.path("materialsVersion").asText());
                assertEquals(view.workflowCondition()!=null,manifest.has("workflowCondition"));
            }
            var next=second.getBean(StudyOperations.class).provision(new StudyOperations.BatchRequest(UUID.randomUUID(),StudyAttempt.Mode.SYNTHETIC,1,cohort)).invitations().getFirst();
            assertNotEquals(issued.getLast().session().workflowCondition(),next.session().workflowCondition());
        }
    }
    @Test void restartPreservesAssignmentFormsAndAgentIdentity() {
        String database=System.getenv("SPRING_DATASOURCE_URL");
        assertNotNull(database,"Use the isolated acceptance runner");
        assertTrue(database.matches("jdbc:mysql://(localhost|127\\.0\\.0\\.1):[0-9]+/prometheus_gptlive_[a-z0-9]+"));
        String token; String version; UUID id; UUID agent;
        StudyTurns.Request request;
        int receiptCount;
        UUID responseId;
        try (var first=new SpringApplicationBuilder(PrometheusApplication.class).web(WebApplicationType.NONE).run()) {
            var sessions=first.getBean(StudySessions.class);
            var invitation=sessions.invite(StudyAttempt.Mode.SYNTHETIC,"signs",null,true);
            version=invitation.session().materialsVersion();token=invitation.token(); id=invitation.session().id();
            sessions.consent(token,StudySessions.SYNTHETIC_CONSENT);
            var answers=new HashMap<String,String>();
            first.getBean(StudyMaterials.class).manifest().pre().forEach(i -> answers.put(i.id(),i.kind().equals("rating7")?"4":"None"));
            sessions.form(token,"pre",answers);
            sessions.form(token,"intention",Map.of("intention","Negotiate simple signs"));
            sessions.form(token,"private",Map.of("private","Open palm means wait"));
            agent=first.getBean(StudyAttemptRepository.class).findById(id).orElseThrow().agentId;
            var turns=first.getBean(StudyTurns.class);
            long cursor=0;
            if (sessions.page(token).camera()) cursor=turns.vision(token,new StudyTurns.VisionRequest(UUID.randomUUID(),0,1,"neutral",0.9,java.time.Instant.now().toString())).committedTurn();
            receiptCount=(int)cursor+1;
            request=new StudyTurns.Request(UUID.randomUUID(),cursor,"What is our current state?");
            var result=turns.submit(token,request);
            assertEquals(StudyTurn.Status.COMMITTED,result.status()); responseId=result.responseEventId();
        }
        try (var restarted=new SpringApplicationBuilder(PrometheusApplication.class).web(WebApplicationType.NONE).run()) {
            var session=restarted.getBean(StudySessions.class).get(token);
            assertEquals(id,session.id()); assertEquals("signs",session.scenario());
            assertEquals(StudyAttempt.Stage.COORDINATION,session.stage());
            assertEquals(agent,restarted.getBean(StudyAttemptRepository.class).findById(id).orElseThrow().agentId);
            assertTrue(restarted.getBean(StudyAgentRegistry.class).contains(agent));
            assertEquals(3,restarted.getBean(StudyFormRepository.class).findByAttemptIdOrderByCreatedAt(id).size());
            var repeated=restarted.getBean(StudyTurns.class).submit(token,request);
            assertEquals(StudyTurn.Status.COMMITTED,repeated.status()); assertEquals(responseId,repeated.responseEventId());
            assertEquals(receiptCount,restarted.getBean(StudyTurnRepository.class).findByAttemptIdOrderByReceivedAt(id).size());
            var exported=restarted.getBean(StudyEvidence.class).export(id);
            assertTrue(exported.path("manifest").path("recordingComplete").asBoolean());
            assertEquals(receiptCount,exported.path("requests").size());
            assertEquals(version,exported.at("/manifest/materialsVersion").asText());
            assertEquals(version,restarted.getBean(StudySessions.class).page(token).session().materialsVersion());
        }
    }
}
