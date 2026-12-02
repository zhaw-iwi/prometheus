package ch.zhaw.prometheus.application.study;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.stereotype.Component;
import com.google.gson.Gson;

/** Versioned research materials, kept separate from model instructions and participant responses. */
@Component
public class StudyMaterials {
    public record Item(String id, String prompt, String kind,boolean optional,String section) {
        public Item(String id,String prompt,String kind){this(id,prompt,kind,false,null);}
    }
    public record Scenario(String id, String title, boolean ready, String task, String privatePrompt,
            Item revision, Item probe, List<Item> understanding, List<String> rubric,List<Integer> sceneProbe) {
        public Scenario { understanding = List.copyOf(understanding); rubric = List.copyOf(rubric);sceneProbe=sceneProbe==null?List.of():List.copyOf(sceneProbe); }
    }
    public record WorkflowStep(String label, String prompt) {}
    public record Workflow(String title, String introduction, List<WorkflowStep> steps, String clarify,
            String improve, String about, String recording, String opening) {
        public Workflow { steps = List.copyOf(steps); }
    }
    public record Manifest(String version, String language, Workflow workflow, List<Scenario> scenarios,
            List<Item> pre, List<Item> post,String debrief) {
        public Manifest { scenarios = List.copyOf(scenarios); pre = List.copyOf(pre); post = List.copyOf(post); }
    }
    private static final Set<String> SCENARIOS = Set.of("guess", "context", "signs");
    private static final String CURRENT = "v7";
    static boolean released(String version) {
        return "hri-text-v5".equals(version) || "hri-text-v6".equals(version) || ("hri-text-" + CURRENT).equals(version);
    }
    private final Manifest manifest;
    public StudyMaterials() { this("camera"); }
    @org.springframework.beans.factory.annotation.Autowired
    public StudyMaterials(@org.springframework.beans.factory.annotation.Value("${prometheus.study.sensing:camera}") String sensing) {
        try (var input = StudyMaterials.class.getResourceAsStream("/hri-study/materials-"+("simulation".equals(sensing)?"v2":CURRENT)+".json")) {
            manifest = parse(new String(Objects.requireNonNull(input).readAllBytes(), StandardCharsets.UTF_8));
        } catch (java.io.IOException failure) { throw new IllegalStateException("Study materials unavailable", failure); }
    }
    public Manifest manifest() { return manifest; }
    public Scenario scenario(String id) {
        return manifest.scenarios().stream().filter(s -> s.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown study scenario"));
    }
    public static Manifest parse(String json) {
        try {
            Manifest value = new Gson().fromJson(json, Manifest.class);
            boolean released = released(value.version());
            require(value.version() != null && (released || value.version().matches("hri-text-v[0-9]+-draft")) && "en".equals(value.language()));
            if (("hri-text-" + CURRENT).equals(value.version())) {
                Workflow guide = value.workflow();
                require(guide != null && guide.steps().size() == 5);
                require(guide.steps().stream().allMatch(step -> nonempty(step.label()) && nonempty(step.prompt())));
                require(List.of(guide.title(), guide.introduction(), guide.clarify(), guide.improve(), guide.about(),
                        guide.recording(), guide.opening()).stream().allMatch(StudyMaterials::nonempty));
            }
            var ids = new HashSet<String>(); var scenarios = new HashSet<String>();
            for (Scenario scenario : value.scenarios()) {
                require(SCENARIOS.contains(scenario.id()) && scenarios.add(scenario.id()));
                require(scenario.ready() == released);
                require(scenario.id().equals("context")?scenario.sceneProbe().equals(List.of(1,2,1)):scenario.sceneProbe().isEmpty());
                require(nonempty(scenario.title()) && nonempty(scenario.task()) && nonempty(scenario.privatePrompt()));
                item(scenario.revision(), ids); item(scenario.probe(), ids);
                require(!scenario.understanding().isEmpty() && !scenario.rubric().isEmpty());
                scenario.understanding().forEach(i -> item(i, ids));
                scenario.rubric().forEach(r -> require(nonempty(r)));
            }
            require(scenarios.equals(SCENARIOS) && !value.pre().isEmpty() && value.post().size() == 8);
            value.pre().forEach(i -> item(i, ids)); value.post().forEach(i -> item(i, ids));
            return value;
        } catch (RuntimeException invalid) { throw new IllegalArgumentException("Invalid study materials", invalid); }
    }
    private static void item(Item item, Set<String> ids) {
        require(item != null && item.id() != null && item.id().matches("[a-z][a-z0-9_.-]{1,79}") && ids.add(item.id()));
        require(nonempty(item.prompt()) && Set.of("text", "rating7", "instruction").contains(item.kind()));
    }
    private static boolean nonempty(String value) { return value != null && !value.isBlank() && value.length() <= 2000; }
    private static void require(boolean condition) { if (!condition) throw new IllegalArgumentException(); }
}
