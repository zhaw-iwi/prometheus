package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import ch.zhaw.prometheus.PrometheusApplication;

/** Two independent application contexts using the runner's owned MySQL schema. */
class StudyRestartIntegrationTest {
    @Test void halfIssuedLevelBlockAndFrozenMaterialsSurviveRestart(){
        var cohort=UUID.randomUUID();StudySessions.Invitation invitation;
        try(var first=new SpringApplicationBuilder(PrometheusApplication.class).web(WebApplicationType.NONE).run()){
            first.getBean(StudyCohorts.class).create(cohort,new StudyCohorts.Definition(StudyAttempt.Mode.SYNTHETIC,"Restart fixture",List.of("L1","L2","L3")));
            invitation=first.getBean(StudyOperations.class).provision(new StudyOperations.BatchRequest(UUID.randomUUID(),StudyAttempt.Mode.SYNTHETIC,1,cohort)).invitations().getFirst();
        }
        try(var second=new SpringApplicationBuilder(PrometheusApplication.class).web(WebApplicationType.NONE).run()){
            var view=second.getBean(StudySessions.class).page(invitation.token()).session();
            assertEquals(invitation.session().id(),view.id());assertEquals(invitation.session().scenario(),view.scenario());
            assertEquals(StudyMaterials.CHALLENGE_PACK,view.challengePack());assertEquals(StudyMaterials.RUBRIC,view.rubricVersion());
            var levels=new HashSet<String>();levels.add(view.scenario());
            second.getBean(StudyOperations.class).provision(new StudyOperations.BatchRequest(UUID.randomUUID(),StudyAttempt.Mode.SYNTHETIC,2,cohort)).invitations().forEach(i->levels.add(i.session().scenario()));
            assertEquals(StudyMaterials.LEVELS,levels);
        }
    }
    @Test void revisedCommitmentAndSpentRoundSurviveRestart() throws Exception {
        var harness=new StudyArenaRestartIntegrationTest();
        var gateway=org.mockito.Mockito.mock(ch.zhaw.prometheus.spi.LanguageModelGateway.class);
        String token;UUID id;com.fasterxml.jackson.databind.JsonNode before;
        try(var first=harness.open(gateway)){
            var f=harness.fixture(first,gateway);
            var invitation=f.prepared("L1",false);token=invitation.token();id=invitation.session().id();
            f.gameScript();f.say(token,"Is it an animal?");
            org.mockito.Mockito.reset(gateway);
            org.mockito.Mockito.when(gateway.infer(org.mockito.Mockito.any())).thenReturn(
                    CareGameTest.update("REPLACE",CareGameTest.contract(5)),CareGameTest.update("START",null));
            f.say(token,"Change the limit to five, without starting.");
            f.procedure.predict(token,Map.of("revision",f.procedure.view(token).revision(),"prediction","SKIP"));
            f.say(token,"I accept the saved proposal. Start now.");
            before=first.getBean(StudyEvidence.class).export(id).at("/assessment/research/history");
            assertEquals(2,before.path("commitments").size());
            assertTrue(before.at("/commitments/0/firstUseId").isTextual());
            assertTrue(before.at("/commitments/1/firstUseId").isNull());
        }
        try(var second=harness.open(gateway)){
            var exported=second.getBean(StudyEvidence.class).export(id);
            assertEquals(before,exported.at("/assessment/research/history"));
            var games=new ArrayList<com.fasterxml.jackson.databind.JsonNode>();
            for(var record:exported.path("records"))if(record.at("/data/study.careGame").isObject())
                games.add(record.at("/data/study.careGame"));
            assertEquals(games.getFirst().path("roundId"),games.getLast().path("roundId"));
            assertEquals(games.getFirst().path("secret"),games.getLast().path("secret"));
            assertEquals(1,games.getLast().path("spent").asInt());
            assertEquals(5,before.at("/commitments/1/terms/limit").asInt());
        }
    }
    @Test void restartPreservesAssignmentFormsAndAgentIdentity() {
        String database=System.getenv("SPRING_DATASOURCE_URL");
        assertNotNull(database,"Use the isolated acceptance runner");
        assertTrue(database.matches("jdbc:mysql://(localhost|127\\.0\\.0\\.1):[0-9]+/prometheus_gptlive_[a-z0-9]+"));
        String token; String version; UUID id; UUID agent;
        StudyTurns.Request request;
        com.fasterxml.jackson.databind.JsonNode history;
        int receiptCount;
        UUID responseId;
        try (var first=new SpringApplicationBuilder(PrometheusApplication.class).web(WebApplicationType.NONE).run()) {
            var sessions=first.getBean(StudySessions.class);
            var invitation=sessions.invite(StudyAttempt.Mode.SYNTHETIC,"L3",null);
            version=invitation.session().materialsVersion();token=invitation.token(); id=invitation.session().id();
            sessions.consent(token,StudySessions.SYNTHETIC_CONSENT);
            var answers=new HashMap<String,String>();
            first.getBean(StudyMaterials.class).manifest().pre().forEach(i -> answers.put(i.id(),i.kind().equals("rating7")?"4":i.kind().equals("choice")?"SKIP":"None"));
            sessions.form(token,"pre",answers);
            sessions.form(token,"intention",Map.of("intention","Negotiate simple signs","intention.status","PREFERENCE"));
            sessions.form(token,"private",Map.of("private","Open palm means wait"));
            agent=first.getBean(StudyAttemptRepository.class).findById(id).orElseThrow().agentId;
            var turns=first.getBean(StudyTurns.class);
            long cursor=0;
            if (sessions.page(token).camera()) cursor=turns.vision(token,new StudyTurns.VisionRequest(UUID.randomUUID(),0,1,"neutral",0.9,java.time.Instant.now().toString(),null,null,null)).committedTurn();
            receiptCount=(int)cursor+1;
            request=new StudyTurns.Request(UUID.randomUUID(),cursor,"What is our current state?");
            var result=turns.submit(token,request);
            assertEquals(StudyTurn.Status.COMMITTED,result.status()); responseId=result.responseEventId();
            history=first.getBean(StudyEvidence.class).export(id).at("/assessment/research/history");
        }
        try (var restarted=new SpringApplicationBuilder(PrometheusApplication.class).web(WebApplicationType.NONE).run()) {
            var session=restarted.getBean(StudySessions.class).get(token);
            assertEquals(id,session.id()); assertEquals("L3",session.scenario());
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
            assertTrue(history.isObject());assertEquals(history,exported.at("/assessment/research/history"));
            assertEquals(version,exported.at("/manifest/materialsVersion").asText());
            assertEquals(version,restarted.getBean(StudySessions.class).page(token).session().materialsVersion());
        }
    }
}
