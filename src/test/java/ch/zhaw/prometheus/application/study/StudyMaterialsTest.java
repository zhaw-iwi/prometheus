package ch.zhaw.prometheus.application.study;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import ch.zhaw.prometheus.agentdefs.core.CoordinationAgent;
import ch.zhaw.prometheus.agentdefs.study.StudyCoordinationAgent;
import ch.zhaw.prometheus.model.event.Event;
class StudyMaterialsTest {
    @Test void soleProtocolHasThreeCumulativeLevelsAndFrozenChallenges(){
        var m=new StudyMaterials();assertEquals(StudyMaterials.LEVELS,m.manifest().scenarios().stream().map(StudyMaterials.Scenario::id).collect(java.util.stream.Collectors.toSet()));
        assertEquals(StudyMaterials.CHALLENGE_PACK,m.manifest().challengePack());assertEquals(8,m.manifest().post().size());
        assertTrue(m.scenario("L1").task().contains("Camera observations are not used during play"));
        assertTrue(m.scenario("L3").rubric().contains("Visible agreed acknowledgement accompanies the clue"));
        for(String old:java.util.List.of("hri-text-v2-draft","hri-text-v7","hri-text-v8","hri-text-v9"))assertThrows(org.springframework.web.server.ResponseStatusException.class,()->m.select(old));
    }
    @Test void privateAccountsRemainOpenAndSeparateFromImplementationChoices(){
        var manifest=new StudyMaterials().manifest();
        assertEquals("text",manifest.intention().getFirst().kind());
        assertTrue(manifest.intention().getFirst().optional());
        assertEquals(java.util.List.of("PREFERENCE","UNDECIDED","NO_PREFERENCE","SKIP"),manifest.intention().getLast().choices());
        assertEquals(java.util.List.of("pre.practice","pre.training","pre.student","pre.chatbot","pre.robot"),
                manifest.pre().stream().map(StudyMaterials.Item::id).toList());
        for(var scenario:manifest.scenarios()){
            assertFalse(scenario.task().toLowerCase().matches(".*(thumb|palm|nod|bow|three turns).*"));
            assertEquals("text",scenario.understanding().getFirst().kind());
        }
    }
    @Test void invalidLevelLanguagePackDuplicateItemAndPrematureReadinessFailClosed(){
        String json=new Gson().toJson(new StudyMaterials().manifest());
        for(String invalid:java.util.List.of(json.replace("hri-cockpit-v2","hri-text-v7"),json.replace("care-game-cases-v1","unknown"),json.replace("\"en\"","\"de\""),json.replace("l1.confidence","l1.readiness"),json.replace("\"L1\"","\"guess\""),json.replace("\"ready\":true","\"ready\":false")))
            assertThrows(IllegalArgumentException.class,()->StudyMaterials.parse(invalid));
    }
    @Test void studyPresentationReusesControlWithoutCorePersonaOrVoice() {
        var study = new StudyCoordinationAgent().createAgent(); var core = new CoordinationAgent().createAgent();
        assertEquals(java.util.List.of(Event.TYPE_USER_UTTERANCE,ch.zhaw.prometheus.agentdefs.study.StudySigns.EVENT,ch.zhaw.prometheus.agentdefs.study.StudyVision.EVENT), study.getInteractionProfile().getSupportedObservations());
        assertFalse(study.getInteractionProfile().isExternalRealtimeSpeech());
        assertEquals("en", study.getLanguageCode());
        assertFalse(study.getCurrentState().getTotalPolicy().contains("Laureline"));
        assertTrue(core.getCurrentState().getTotalPolicy().contains("Laureline"));
        assertEquals(core.reachableStates().size(), study.reachableStates().size());
        assertTrue(core.getInteractionProfile().isExternalRealtimeSpeech());
    }
}
