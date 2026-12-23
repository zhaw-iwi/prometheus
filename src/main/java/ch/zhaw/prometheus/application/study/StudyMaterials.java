package ch.zhaw.prometheus.application.study;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.stereotype.Component;
import com.google.gson.Gson;

/** The sole active protocol. Issuance stores a complete immutable copy for each attempt. */
@Component
public class StudyMaterials {
    public static final String VERSION = "hri-cockpit-v3";
    public static final String CHALLENGE_PACK = "care-game-cases-v3";
    public static final String RUBRIC = "care-game-rubric-v2";
    public static final Set<String> LEVELS = Set.of("L1", "L2", "L3");
    public record Item(String id,String prompt,String kind,boolean optional,String section,List<String> choices) {
        public Item { choices=choices==null?List.of():List.copyOf(choices); }
        public Item(String id,String prompt,String kind){this(id,prompt,kind,false,null,List.of());}
        public Item(String id,String prompt,String kind,boolean optional,String section){this(id,prompt,kind,optional,section,List.of());}
    }
    public record Scenario(String id,String title,boolean ready,String task,List<WorkflowStep> guide) {
        public Scenario { guide=List.copyOf(guide); }
    }
    public record WorkflowStep(String label,String prompt) {}
    public record Workflow(String title,String introduction,List<WorkflowStep> steps,String clarify,
            String improve,String about,String recording,String opening) {
        public Workflow { steps=List.copyOf(steps); }
    }
    public record Manifest(String version,String language,String challengePack,String rubricVersion,
            Workflow workflow,String welcome,String brief,String start,String evaluation,String comparison,
            List<Scenario> scenarios,List<Item> pre,List<Item> assessment,List<Item> post,String debrief) {
        public Manifest {
            scenarios=List.copyOf(scenarios);pre=List.copyOf(pre);
            assessment=List.copyOf(assessment);post=List.copyOf(post);
        }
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
                require(nonempty(scenario.title()) && nonempty(scenario.task()));
                steps(scenario.guide());
            }
            require(levels.equals(LEVELS) && List.of(value.welcome(),value.brief(),value.start(),
                    value.evaluation(),value.comparison(),value.debrief()).stream().allMatch(StudyMaterials::nonempty));
            check(value.pre(),"B1 B2 B3 B4 B5 B6",ids);
            check(value.assessment(),"A1 A2 A3 A4",ids);
            check(value.post(),"U1 U2 P1 P2 P3 P4 I1 I2 G1 G2 G3 G4 G5 G6 G7 E1 O1 O2",ids);
            return value;
        } catch(RuntimeException invalid){throw new IllegalArgumentException("Invalid study materials",invalid);}
    }
    private static void steps(List<WorkflowStep> steps){require(steps.size()==5 && steps.stream().allMatch(s->nonempty(s.label()) && nonempty(s.prompt())));}
    private static void check(List<Item> fields,String order,Set<String> ids){
        require(fields.stream().map(Item::id).toList().equals(List.of(order.split(" "))));
        for(var item:fields){
            require(ids.add(item.id()) && nonempty(item.prompt()));
            if(item.id().startsWith("B")){
                require("choice".equals(item.kind()) && item.choices().contains("SKIP")
                        && item.choices().size()>=3 && new HashSet<>(item.choices()).size()==item.choices().size()
                        && item.choices().stream().allMatch(StudyMaterials::nonempty));
            } else {
                require(item.optional() && item.choices().isEmpty() && item.id().substring(0,1).equals(item.section()));
                require((item.id().startsWith("O")?"text":"rating7").equals(item.kind()));
            }
        }
    }
    private static boolean nonempty(String value){return value!=null && !value.isBlank() && value.length()<=2000;}
    private static void require(boolean condition){if(!condition)throw new IllegalArgumentException();}
}
