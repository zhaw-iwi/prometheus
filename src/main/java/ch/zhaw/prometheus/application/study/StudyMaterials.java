package ch.zhaw.prometheus.application.study;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.stereotype.Component;
import com.google.gson.Gson;

/** The sole active protocol. Issuance stores a complete immutable copy for each attempt. */
@Component
public class StudyMaterials {
    public static final String VERSION = "hri-cockpit-v2";
    public static final String CHALLENGE_PACK = "care-game-cases-v1";
    public static final String RUBRIC = "care-game-rubric-v1";
    public static final Set<String> LEVELS = Set.of("L1", "L2", "L3");
    public record Item(String id,String prompt,String kind,boolean optional,String section,List<String> choices) {
        public Item { choices=choices==null?List.of():List.copyOf(choices); }
        public Item(String id,String prompt,String kind){this(id,prompt,kind,false,null,List.of());}
        public Item(String id,String prompt,String kind,boolean optional,String section){this(id,prompt,kind,optional,section,List.of());}
    }
    public record Scenario(String id,String title,boolean ready,String task,String privatePrompt,
            List<Item> understanding,List<String> rubric,List<WorkflowStep> guide) {
        public Scenario { understanding=List.copyOf(understanding);rubric=List.copyOf(rubric);guide=List.copyOf(guide); }
    }
    public record WorkflowStep(String label,String prompt) {}
    public record Workflow(String title,String introduction,List<WorkflowStep> steps,String clarify,
            String improve,String about,String recording,String opening) {
        public Workflow { steps=List.copyOf(steps); }
    }
    public record Manifest(String version,String language,String challengePack,String rubricVersion,
            Workflow workflow,List<Scenario> scenarios,List<Item> pre,List<Item> intention,List<Item> post,String debrief) {
        public Manifest { scenarios=List.copyOf(scenarios);pre=List.copyOf(pre);intention=List.copyOf(intention);post=List.copyOf(post); }
    }
    private final Manifest manifest;
    public StudyMaterials() {
        try(var input=StudyMaterials.class.getResourceAsStream("/hri-study/materials.json")) {
            manifest=parse(new String(Objects.requireNonNull(input).readAllBytes(),StandardCharsets.UTF_8));
        } catch(java.io.IOException failure) { throw new IllegalStateException("Study materials unavailable",failure); }
    }
    public Manifest manifest(){return manifest;}
    public Manifest select(String version){
        if(version==null || VERSION.equals(version))return manifest;
        throw StudySessions.failure(org.springframework.http.HttpStatus.BAD_REQUEST,"Unavailable materials version");
    }
    public Scenario scenario(String id){return manifest.scenarios().stream().filter(s->s.id().equals(id)).findFirst()
            .orElseThrow(()->new IllegalArgumentException("Unknown task level"));}
    public static Manifest parse(String json){
        try {
            var value=new Gson().fromJson(json,Manifest.class);
            require(VERSION.equals(value.version()) && "en".equals(value.language()));
            require(CHALLENGE_PACK.equals(value.challengePack()) && RUBRIC.equals(value.rubricVersion()));
            var guide=value.workflow();require(guide!=null);steps(guide.steps());
            require(List.of(guide.title(),guide.introduction(),guide.clarify(),guide.improve(),guide.about(),guide.recording(),guide.opening()).stream().allMatch(StudyMaterials::nonempty));
            var ids=new HashSet<String>();var levels=new HashSet<String>();
            for(var scenario:value.scenarios()){
                require(LEVELS.contains(scenario.id()) && levels.add(scenario.id()) && scenario.ready());
                require(nonempty(scenario.title()) && nonempty(scenario.task()) && nonempty(scenario.privatePrompt()));
                steps(scenario.guide());require(!scenario.understanding().isEmpty() && !scenario.rubric().isEmpty());
                scenario.understanding().forEach(i->item(i,ids));scenario.rubric().forEach(r->require(nonempty(r)));
            }
            require(levels.equals(LEVELS) && !value.pre().isEmpty() && value.post().size()==8 && nonempty(value.debrief()));
            require(value.intention().size()==2);
            value.intention().forEach(i->item(i,ids));
            value.pre().forEach(i->item(i,ids));value.post().forEach(i->item(i,ids));return value;
        } catch(RuntimeException invalid){throw new IllegalArgumentException("Invalid study materials",invalid);}
    }
    private static void steps(List<WorkflowStep> steps){require(steps.size()==5 && steps.stream().allMatch(s->nonempty(s.label()) && nonempty(s.prompt())));}
    private static void item(Item item,Set<String> ids){
        require(item!=null && item.id()!=null && item.id().matches("[a-z][a-z0-9_.-]{1,79}") && ids.add(item.id()));
        require(nonempty(item.prompt()) && Set.of("text","rating7","choice").contains(item.kind()));
        require(item.kind().equals("choice")?!item.choices().isEmpty() && item.choices().stream().allMatch(StudyMaterials::nonempty):item.choices().isEmpty());
    }
    private static boolean nonempty(String value){return value!=null && !value.isBlank() && value.length()<=2000;}
    private static void require(boolean condition){if(!condition)throw new IllegalArgumentException();}
}
