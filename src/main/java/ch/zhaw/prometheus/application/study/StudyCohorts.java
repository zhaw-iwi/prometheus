package ch.zhaw.prometheus.application.study;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static ch.zhaw.prometheus.application.study.StudySessions.failure;

@Service
public class StudyCohorts {
    public record Definition(StudyAttempt.Mode mode,String name,List<String> tasks,String materialsVersion) {
        public Definition(StudyAttempt.Mode mode,String name,List<String> tasks){this(mode,name,tasks,null);}
    }
    public record View(UUID id,StudyAttempt.Mode mode,String name,List<String> tasks,String materialsVersion) {}
    private final StudyCohortRepository cohorts;
    private final StudyMaterials materials;
    public StudyCohorts(StudyCohortRepository cohorts, StudyMaterials materials) {
        this.cohorts=cohorts;
        this.materials=materials;
    }
    @Transactional
    public View create(UUID id, Definition definition) {
        if (definition.mode()==null || definition.name()==null || definition.name().isBlank() || definition.name().strip().length()>100)
            throw failure(HttpStatus.BAD_REQUEST,"Choose a dataset and a cohort name of 1–100 characters");
        var tasks=definition.tasks();
        var selectedMaterials=materials.select(definition.materialsVersion());
        var available=selectedMaterials.scenarios().stream().filter(s -> definition.mode()==StudyAttempt.Mode.SYNTHETIC || s.ready())
                .map(StudyMaterials.Scenario::id).toList();
        if (tasks==null || tasks.isEmpty() || tasks.stream().anyMatch(t -> t==null || !available.contains(t)) || new HashSet<>(tasks).size()!=tasks.size())
            throw failure(HttpStatus.BAD_REQUEST,"Choose one or more distinct available tasks");
        if(definition.mode()!=StudyAttempt.Mode.SYNTHETIC && !Set.copyOf(tasks).equals(StudyMaterials.LEVELS))
            throw failure(HttpStatus.BAD_REQUEST,"Human cohorts require all three tasks");
        String name=definition.name().strip(), selected=String.join(",",tasks.stream().sorted().toList());
        cohorts.createIfAbsent(id,definition.mode().name(),name,selected,selectedMaterials.version());
        var cohort=cohorts.lock(id).orElseThrow();
        if (!name.equals(cohort.name) || !selected.equals(cohort.tasks) || definition.mode()!=cohort.mode || !selectedMaterials.version().equals(view(cohort).materialsVersion()))
            throw failure(HttpStatus.CONFLICT,"Cohort identifier already used");
        return view(cohort);
    }
    @Transactional(readOnly=true)
    public List<View> list(StudyAttempt.Mode mode) {
        return cohorts.findByModeOrderByNameAscIdAsc(mode).stream().map(this::view).toList();
    }
    StudyCohort require(UUID id,StudyAttempt.Mode mode,boolean lock) {
        var found=lock?cohorts.lock(id):cohorts.findById(id);
        return found.filter(c->c.mode==mode).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Cohort not found in this dataset"));
    }
    private View view(StudyCohort c) { return new View(c.id,c.mode,c.name,c.scenarios(),c.materialsVersion==null?materials.manifest().version():c.materialsVersion); }
}
