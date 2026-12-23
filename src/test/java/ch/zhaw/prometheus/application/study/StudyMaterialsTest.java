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
        assertEquals(StudyMaterials.CHALLENGE_PACK,m.manifest().challengePack());assertEquals(18,m.manifest().post().size());
        assertTrue(m.scenario("L1").task().contains("written clue"));
        assertTrue(m.scenario("L3").task().contains("move"));
        for(String old:java.util.List.of("hri-text-v2-draft","hri-text-v7","hri-text-v8","hri-text-v9"))assertThrows(org.springframework.web.server.ResponseStatusException.class,()->m.select(old));
    }
    @Test void oneBriefAndThreePrivateQuestionnaires(){
        var m=new StudyMaterials().manifest();
        assertEquals(6,m.pre().size());assertEquals(4,m.assessment().size());
        assertEquals("B6",m.pre().getLast().id());
        assertEquals("O2",m.post().getLast().id());
        assertFalse(m.scenarios().getFirst().task().contains("hand"));
        assertTrue(m.brief().contains("keeps it secret"));
    }
    @Test void invalidLevelLanguagePackDuplicateItemAndPrematureReadinessFailClosed(){
        String json=new Gson().toJson(new StudyMaterials().manifest());
        for(String invalid:java.util.List.of(json.replace("hri-cockpit-v3","hri-text-v7"),json.replace("care-game-cases-v3","unknown"),json.replace("\"en\"","\"de\""),json.replace("A3","A4"),json.replace("\"L1\"","\"guess\""),json.replace("\"ready\":true","\"ready\":false")))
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
