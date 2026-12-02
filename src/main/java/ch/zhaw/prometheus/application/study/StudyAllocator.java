package ch.zhaw.prometheus.application.study;

import java.security.SecureRandom;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;

/** Persisted randomized blocks of three; replacements do not redraw or consume an allocation. */
@Service
public class StudyAllocator {
    public record Assignment(String scenario,long ordinal){}
    private final StudyAllocationRepository allocations;
    private final StudyMaterials materials;
    private final SecureRandom random=new SecureRandom();
    private final StudyAttemptRepository attempts;
    public StudyAllocator(StudyAllocationRepository allocations,StudyMaterials materials,StudyAttemptRepository attempts){this.allocations=allocations;this.materials=materials;this.attempts=attempts;}
    /** Caller holds the cohort row lock through issuance. Erased participants no longer count. */
    List<Assignment> forCohort(StudyCohort cohort,int count) {
        var counts=new LinkedHashMap<String,Long>();
        cohort.scenarios().forEach(task->counts.put(task,0L));
        attempts.taskCounts(cohort.id).forEach(row->counts.put(row.getScenario(),row.getMembers()));
        long ordinal=attempts.lastOrdinal(cohort.id);
        var assignments=new ArrayList<Assignment>(count);
        for(int i=0;i<count;i++) {
            long least=Collections.min(counts.values());
            var tied=counts.keySet().stream().filter(task->counts.get(task)==least).toList();
            String task=tied.get(random.nextInt(tied.size()));
            assignments.add(new Assignment(task,++ordinal));
            counts.put(task,least+1);
        }
        return assignments;
    }
    // Each cohort/task owns its own shuffled pairs. The caller holds the cohort lock until commit.
    StudyAttempt.WorkflowCondition nextCondition(StudyCohort cohort,String scenario) {
        String key="workflow:"+cohort.id+":"+scenario;
        allocations.ensure(key);
        var row=allocations.lock(key).orElseThrow();
        if (row.index%2==0) row.blockOrder=random.nextBoolean()?"MAP,CONTROL":"CONTROL,MAP";
        String selected=row.blockOrder.split(",")[(int)(row.index%2)];
        row.index++;
        return StudyAttempt.WorkflowCondition.valueOf(selected);
    }

    @Transactional
    public Assignment next(StudyAttempt.Mode mode){
        var manifest=materials.manifest();var available=manifest.scenarios().stream().filter(s->mode==StudyAttempt.Mode.SYNTHETIC || s.ready()).map(StudyMaterials.Scenario::id).sorted().toList();
        if(available.size()!=3)throw StudySessions.failure(HttpStatus.CONFLICT,"All three scenarios must be ready for allocation");
        String key=mode+":"+manifest.version();allocations.ensure(key);var row=allocations.lock(key).orElseThrow();
        if(row.index%3==0){var order=new ArrayList<>(available);Collections.shuffle(order,random);row.blockOrder=String.join(",",order);}
        String assigned=row.blockOrder.split(",")[(int)(row.index%3)];long ordinal=++row.index;allocations.saveAndFlush(row);
        return new Assignment(assigned,ordinal);
    }
}
