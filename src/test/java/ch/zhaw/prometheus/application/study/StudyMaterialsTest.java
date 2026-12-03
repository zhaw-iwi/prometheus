package ch.zhaw.prometheus.application.study;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import ch.zhaw.prometheus.agentdefs.core.CoordinationAgent;
import ch.zhaw.prometheus.agentdefs.study.StudyCoordinationAgent;
import ch.zhaw.prometheus.model.event.Event;

class StudyMaterialsTest {
    @Test void releaseOpensThreeCameraTasksAndKeepsSimulationSynthetic() {
        var materials = new StudyMaterials();
        assertEquals(3, materials.manifest().scenarios().size());
        assertTrue(materials.manifest().scenarios().stream().allMatch(StudyMaterials.Scenario::ready));
        assertTrue(new StudyMaterials("simulation").manifest().scenarios().stream().noneMatch(StudyMaterials.Scenario::ready));
        assertEquals(8, materials.manifest().post().size());
        assertThrows(IllegalArgumentException.class, () -> materials.scenario("unknown"));
    }
    @Test void cameraCardUpgradePreservesEarlierInvitations() throws Exception {
        StudyMaterials.Manifest previous;
        try (var resource = getClass().getResourceAsStream("/hri-study/materials-v4.json")) {
            previous = StudyMaterials.parse(new String(resource.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        }
        var current = new StudyMaterials("camera");
        var attempt = new StudyAttempt();
        attempt.materialsVersion = previous.version();
        assertTrue(StudySessions.camera(attempt));
        attempt.materialsVersion = current.manifest().version();
        assertEquals("hri-text-v7", attempt.materialsVersion);
        assertTrue(StudySessions.camera(attempt));
        try (var resource = getClass().getResourceAsStream("/hri-study/materials-v5.json")) {
            var issued = StudyMaterials.parse(new String(resource.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            attempt.materialsVersion = issued.version();
            assertTrue(StudySessions.camera(attempt));
            for (var scenario : issued.scenarios()) {
                assertEquals(scenario.understanding(), current.scenario(scenario.id()).understanding());
            }
        }
        attempt.materialsVersion = new StudyMaterials("simulation").manifest().version();
        assertFalse(StudySessions.camera(attempt));
        assertFalse(previous.scenarios().get(0).ready());
        try (var resource = getClass().getResourceAsStream("/hri-study/materials-v6.json")) {
            var issued = StudyMaterials.parse(new String(resource.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            assertNull(issued.workflow());
            assertTrue(StudyMaterials.released(issued.version()));
            assertEquals(5, current.manifest().workflow().steps().size());
        }
        assertEquals(previous.pre(), current.manifest().pre());
        assertEquals(previous.post(), current.manifest().post());
    }
    @Test void numberedCameraGuidesPreserveTimingAndTheAlternativeLimit() {
        var redesign=new StudyMaterials().select(StudyMaterials.REDESIGN);
        for(var scenario:redesign.scenarios()) {
            var steps=scenario.guide();
            assertEquals(5,steps.size());
            if(scenario.id().equals("guess")) assertTrue(steps.get(3).label().contains("five if you started with three"));
            if(scenario.id().equals("signs")) {
                assertTrue(steps.get(2).prompt().contains("type Resume"));
                assertTrue(steps.get(3).label().contains("swap"));
            }
            if(scenario.id().equals("context")) {
                assertTrue(steps.get(3).label().contains("While paused"));
                assertTrue(steps.get(4).label().contains("resume"));
            }
        }
    }
    @Test void invalidIdsLanguageAndPrematureReadinessFailClosed() {
        String json = new Gson().toJson(new StudyMaterials().manifest());
        for (String invalid : new String[]{json.replace("hri-text-v7", "hri-text-v4-draft"), json.replace("\"ready\":true", "\"ready\":false"),
                json.replace("\"en\"", "\"de\""), json.replace("guess.roles", "guess.limit"),
                json.replace("\"guess\"", "\"other\"")})
            assertThrows(IllegalArgumentException.class, () -> StudyMaterials.parse(invalid));
    }
    @Test void studyPresentationReusesControlWithoutCorePersonaOrVoice() {
        var study = new StudyCoordinationAgent().createAgent(); var core = new CoordinationAgent().createAgent();
        assertEquals(java.util.List.of(Event.TYPE_USER_UTTERANCE,Event.TYPE_HUMAN_PRESENCE,ch.zhaw.prometheus.agentdefs.study.StudySigns.EVENT,ch.zhaw.prometheus.agentdefs.study.StudyVision.EVENT), study.getInteractionProfile().getSupportedObservations());
        assertFalse(study.getInteractionProfile().isExternalRealtimeSpeech());
        assertEquals("en", study.getLanguageCode());
        assertFalse(study.getCurrentState().getTotalPolicy().contains("Laureline"));
        assertTrue(core.getCurrentState().getTotalPolicy().contains("Laureline"));
        assertEquals(core.reachableStates().size(), study.reachableStates().size());
        assertTrue(core.getInteractionProfile().isExternalRealtimeSpeech());
    }
}
