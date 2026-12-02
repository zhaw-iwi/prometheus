package ch.zhaw.prometheus.application.study;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;
import ch.zhaw.prometheus.repositories.AgentRepository;
import static org.junit.jupiter.api.Assertions.*;
import static ch.zhaw.prometheus.application.study.StudyAttempt.Mode.*;

@SpringBootTest(properties={"prometheus.study.sensing=camera","prometheus.study.collection-enabled=true",
        "prometheus.study.max-active=5","prometheus.study.information-version=test","prometheus.study.information-text=Test information",
        "prometheus.runtime.tick.enabled=false"})
class StudyCohortsIntegrationTest {
    @Autowired StudyCohorts cohorts;
    @Autowired StudyOperations ops;
    @Autowired StudySessions sessions;
    @Autowired StudyErasure erase;
    @Autowired StudyAttemptRepository attempts;
    @Autowired StudyRecordRepository records;
    @Autowired StudyFormRepository forms;
    @Autowired StudyTurnRepository turns;
    @Autowired AgentRepository agents;
    @Autowired StudyAgentRegistry ownership;
    @Autowired StudyEvidence evidence;
    @Autowired StudyMaterials materials;
    @Autowired StudyBatchRepository batches;

    @Test void selectiveAllocationSurvivesBatchesAndDeletionErasesOnlyTheSelectedFamily() {
        var pair=cohorts.create(UUID.randomUUID(),new StudyCohorts.Definition(PILOT,"Without helper",List.of("signs","guess")));
        var helper=cohorts.create(UUID.randomUUID(),new StudyCohorts.Definition(MAIN,"With helper",List.of("context")));
        var first=ops.provision(new StudyOperations.BatchRequest(UUID.randomUUID(),PILOT,1,pair.id())).invitations().getFirst();
        var request=new StudyOperations.BatchRequest(UUID.randomUUID(),PILOT,3,pair.id());
        var more=ops.provision(request).invitations();
        var before=ops.list(PILOT,0,50,pair.id()).attempts();
        assertEquals(4,before.size());
        assertEquals(2,before.stream().filter(a->a.session().scenario().equals("guess")).count());
        assertEquals(2,before.stream().filter(a->a.session().scenario().equals("signs")).count());
        var external=ops.provision(new StudyOperations.BatchRequest(UUID.randomUUID(),MAIN,2,helper.id())).invitations();
        assertTrue(external.stream().allMatch(i->i.session().scenario().equals("context")));
        assertThrows(ResponseStatusException.class,()->ops.provision(new StudyOperations.BatchRequest(UUID.randomUUID(),MAIN,1,pair.id())));
        var removed=more.getFirst();
        sessions.consent(removed.token(),"test");
        var answers=new HashMap<String,String>();
        materials.manifest().pre().forEach(i->answers.put(i.id(),i.kind().equals("rating7")?"4":"None"));
        sessions.form(removed.token(),"pre",answers);
        sessions.form(removed.token(),"intention",Map.of("intention","private test intention"));
        sessions.form(removed.token(),"private",Map.of("private","private test answer"));
        var agent=attempts.findById(removed.session().id()).orElseThrow().agentId;
        assertTrue(ownership.contains(agent));
        ops.assist(removed.session().id(),new StudyOperations.Assistance(UUID.randomUUID(),"TECHNICAL","Helped with camera"));
        var replacement=sessions.invite(PILOT,null,removed.session().id());
        assertEquals(pair.id(),replacement.session().cohortId());
        erase.session(replacement.session().id());
        erase.session(removed.session().id());
        for(var i:List.of(removed,replacement)) {
            UUID id=i.session().id();
            assertThrows(ResponseStatusException.class,()->sessions.page(i.token()));
            assertThrows(ResponseStatusException.class,()->evidence.export(id));
            assertTrue(records.findByAttemptIdOrderByRecordedAt(id).isEmpty());
            assertTrue(forms.findByAttemptIdOrderByCreatedAt(id).isEmpty());
            assertEquals(0,turns.countByAttemptId(id));
        }
        assertFalse(agents.existsById(agent));
        assertFalse(ownership.contains(agent));
        assertEquals(2,ops.provision(request).invitations().size());
        var refill=ops.provision(new StudyOperations.BatchRequest(UUID.randomUUID(),PILOT,1,pair.id())).invitations().getFirst();
        assertEquals(removed.session().scenario(),refill.session().scenario());
        assertEquals(4,ops.dataset(PILOT,pair.id()).path("attempts").size());
        erase.cohort(pair.id());
        erase.cohort(pair.id());
        assertThrows(ResponseStatusException.class,()->sessions.get(first.token()));
        assertThrows(ResponseStatusException.class,()->ops.provision(request));
        assertFalse(batches.existsById(request.requestId()));
        assertTrue(cohorts.list(PILOT).stream().noneMatch(c->c.id().equals(pair.id())));
        assertEquals(2,ops.list(MAIN,0,50,helper.id()).total());
        assertEquals(MAIN,sessions.get(external.getFirst().token()).mode());
    }
    @Test void redesignIsChosenAtCohortCreationAndFrozenOnIssue() {
        var tasks=List.of("signs","guess","context");
        for (String version:List.of("hri-text-v7",StudyMaterials.REDESIGN)) {
            var cohort=cohorts.create(UUID.randomUUID(),new StudyCohorts.Definition(SYNTHETIC,"Local fixtures",tasks,version));
            var batch=ops.provision(new StudyOperations.BatchRequest(UUID.randomUUID(),SYNTHETIC,3,cohort.id()));
            assertEquals(Set.copyOf(tasks),new HashSet<>(batch.invitations().stream().map(i->i.session().scenario()).toList()));
            for(var invitation:batch.invitations()) {
                var token=invitation.token();
                assertEquals(version,invitation.session().materialsVersion());
                assertNull(sessions.page(token).guide());
                sessions.consent(token,StudySessions.SYNTHETIC_CONSENT);
                var answers=new HashMap<String,String>();
                materials.manifest().pre().forEach(i->answers.put(i.id(),i.kind().equals("rating7")?"4":"Synthetic"));
                sessions.form(token,"pre",answers);
                assertNull(sessions.page(token).guide());
                sessions.form(token,"intention",Map.of("intention","My fictional plan"));
                var guide=sessions.page(token).guide();
                if (version.equals(StudyMaterials.REDESIGN)) assertEquals(5,guide.size());
                else assertNull(guide);
                assertEquals(version,evidence.export(invitation.session().id()).at("/manifest/materialsVersion").asText());
                var replacement=sessions.invite(SYNTHETIC,null,invitation.session().id());
                assertEquals(version,replacement.session().materialsVersion());
            }
            assertEquals(version,ops.provision(new StudyOperations.BatchRequest(UUID.randomUUID(),SYNTHETIC,1,cohort.id())).invitations().getFirst().session().materialsVersion());
        }
    }
    @Test void concurrentBatchesPersistBalancedWorkflowPairsPerTask() throws Exception {
        var tasks=List.of("guess","context","signs");
        var cohort=cohorts.create(UUID.randomUUID(),new StudyCohorts.Definition(SYNTHETIC,"Workflow comparison",tasks,StudyMaterials.WORKFLOW_COMPARISON));
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var requests=java.util.stream.IntStream.range(0,2).mapToObj(i->
                    new StudyOperations.BatchRequest(UUID.randomUUID(),SYNTHETIC,3,cohort.id())).toList();
            var jobs=requests.stream().map(request->pool.submit(()->ops.provision(request))).toList();
            var pairs=new HashMap<String,Set<StudyAttempt.WorkflowCondition>>();
            for(var job:jobs) for(var invitation:job.get().invitations()) {
                var original=invitation.session();
                var reloaded=sessions.page(invitation.token()).session();
                assertEquals(original.id(),reloaded.id());assertEquals(original.workflowCondition(),reloaded.workflowCondition());
                assertEquals(original.workflowCondition().name(),evidence.export(original.id()).at("/manifest/workflowCondition").asText());
                pairs.computeIfAbsent(original.scenario(),key->new HashSet<>()).add(original.workflowCondition());
                var replacement=sessions.invite(SYNTHETIC,null,original.id()).session();
                assertEquals(original.participantId(),replacement.participantId());
                assertEquals(original.workflowCondition(),replacement.workflowCondition());
                assertEquals(original.scenario(),replacement.scenario());
                assertEquals(original.materialsVersion(),replacement.materialsVersion());
            }
            for(String task:tasks)assertEquals(EnumSet.allOf(StudyAttempt.WorkflowCondition.class),pairs.get(task));
            for(var request:requests)assertTrue(ops.provision(request).replay());
        } finally { pool.shutdownNow(); }
    }
    @Test void validationAndLegacySessionErasure() {
        for(var invalid:List.of(List.<String>of(),List.of("guess","guess"),List.of("unrecognized")))
            assertThrows(ResponseStatusException.class,()->cohorts.create(UUID.randomUUID(),new StudyCohorts.Definition(PILOT,"Example",invalid)));
        var request=new StudyOperations.BatchRequest(UUID.randomUUID(),SYNTHETIC,2);
        var legacy=ops.provision(request).invitations();
        erase.session(legacy.getFirst().session().id());
        var replay=ops.provision(request);
        assertTrue(replay.replay());
        assertEquals(List.of(legacy.getLast().session().id()),replay.invitations().stream().map(i->i.session().id()).toList());
    }
}
