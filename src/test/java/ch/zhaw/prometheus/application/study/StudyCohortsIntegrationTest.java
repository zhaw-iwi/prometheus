package ch.zhaw.prometheus.application.study;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;
import ch.zhaw.prometheus.repositories.AgentRepository;
import static org.junit.jupiter.api.Assertions.*;
import static ch.zhaw.prometheus.application.study.StudyAttempt.Mode.*;

@SpringBootTest(properties={"prometheus.study.sensing=camera","prometheus.study.collection-enabled=true","prometheus.study.collection-mode=PILOT",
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
        var pair=cohorts.create(UUID.randomUUID(),new StudyCohorts.Definition(PILOT,"All levels",List.of("L3","L1","L2")));
        var helper=cohorts.create(UUID.randomUUID(),new StudyCohorts.Definition(SYNTHETIC,"Another dataset",List.of("L2")));
        var first=ops.provision(new StudyOperations.BatchRequest(UUID.randomUUID(),PILOT,1,pair.id())).invitations().getFirst();
        var request=new StudyOperations.BatchRequest(UUID.randomUUID(),PILOT,3,pair.id());
        var more=ops.provision(request).invitations();
        var before=ops.list(PILOT,0,50,pair.id()).attempts();
        assertEquals(4,before.size());
        assertEquals(StudyMaterials.LEVELS,java.util.stream.Stream.of(first,more.get(0),more.get(1))
                .map(i->i.session().scenario()).collect(java.util.stream.Collectors.toSet()));
        assertThrows(ResponseStatusException.class,()->cohorts.create(UUID.randomUUID(),
                new StudyCohorts.Definition(PILOT,"Subset",List.of("L1"))));
        var external=ops.provision(new StudyOperations.BatchRequest(UUID.randomUUID(),SYNTHETIC,2,helper.id())).invitations();
        assertTrue(external.stream().allMatch(i->i.session().scenario().equals("L2")));
        assertThrows(ResponseStatusException.class,()->ops.provision(new StudyOperations.BatchRequest(UUID.randomUUID(),MAIN,1,pair.id())));
        var removed=more.getFirst();
        sessions.consent(removed.token(),"test",true,false);
        var answers=new HashMap<String,String>();
        materials.manifest().pre().forEach(i->answers.put(i.id(),i.kind().equals("rating7")?"4":i.kind().equals("choice")?"SKIP":"None"));
        sessions.form(removed.token(),"pre",answers);

        sessions.start(removed.token());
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
            assertTrue(records.findByAttemptIdOrderByAppendOrder(id).isEmpty());
            assertTrue(forms.findByAttemptIdOrderByCreatedAt(id).isEmpty());
            assertEquals(0,turns.countByAttemptId(id));
        }
        assertFalse(agents.existsById(agent));
        assertFalse(ownership.contains(agent));
        assertEquals(2,ops.provision(request).invitations().size());
        var refill=ops.provision(new StudyOperations.BatchRequest(UUID.randomUUID(),PILOT,1,pair.id())).invitations().getFirst();
        assertEquals(5L,refill.session().allocationOrdinal());
        assertEquals(4,ops.dataset(PILOT,pair.id()).path("attempts").size());
        erase.cohort(pair.id());
        erase.cohort(pair.id());
        assertThrows(ResponseStatusException.class,()->sessions.get(first.token()));
        assertThrows(ResponseStatusException.class,()->ops.provision(request));
        assertFalse(batches.existsById(request.requestId()));
        assertTrue(cohorts.list(PILOT).stream().noneMatch(c->c.id().equals(pair.id())));
        assertEquals(2,ops.list(SYNTHETIC,0,50,helper.id()).total());
        assertEquals(SYNTHETIC,sessions.get(external.getFirst().token()).mode());
    }
    @Test void concurrentBatchesPersistBalancedLevelsAndReplacementsKeepTheFrozenContract() throws Exception {
        var cohort=cohorts.create(UUID.randomUUID(),new StudyCohorts.Definition(SYNTHETIC,"V2 fixtures",List.of("L1","L2","L3")));
        try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)){
            var requests=java.util.stream.IntStream.range(0,2).mapToObj(i->new StudyOperations.BatchRequest(UUID.randomUUID(),SYNTHETIC,3,cohort.id())).toList();
            var jobs=requests.stream().map(request->pool.submit(()->ops.provision(request))).toList();
            var levels=new HashMap<String,Integer>();
            for(var job:jobs)for(var invitation:job.get().invitations()){
                var original=invitation.session();var reloaded=sessions.page(invitation.token()).session();
                assertEquals(original.id(),reloaded.id());assertNull(reloaded.scenario());assertEquals(original.scenario(),sessions.inspect(original.id()).scenario());
                levels.merge(original.scenario(),1,Integer::sum);
                var replacement=sessions.invite(SYNTHETIC,null,original.id()).session();
                assertEquals(original.participantId(),replacement.participantId());assertEquals(original.scenario(),replacement.scenario());
                assertEquals(original.materialsVersion(),replacement.materialsVersion());assertEquals(original.challengePack(),replacement.challengePack());assertEquals(original.rubricVersion(),replacement.rubricVersion());
                assertFalse(evidence.export(original.id()).toString().contains("workflowCondition"));
            }
            for(String level:StudyMaterials.LEVELS)assertEquals(2,levels.get(level));
            for(var request:requests)assertTrue(ops.provision(request).replay());
        }
    }
    @Test void validationAndSessionErasure() {
        for(var invalid:List.of(List.<String>of(),List.of("L1","L1"),List.of("unrecognized")))
            assertThrows(ResponseStatusException.class,()->cohorts.create(UUID.randomUUID(),new StudyCohorts.Definition(PILOT,"Example",invalid)));
        var request=new StudyOperations.BatchRequest(UUID.randomUUID(),SYNTHETIC,2);
        var legacy=ops.provision(request).invitations();
        erase.session(legacy.getFirst().session().id());
        var replay=ops.provision(request);
        assertTrue(replay.replay());
        assertEquals(List.of(legacy.getLast().session().id()),replay.invitations().stream().map(i->i.session().id()).toList());
    }
}
