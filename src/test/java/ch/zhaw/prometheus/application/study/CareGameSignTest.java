package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.google.gson.*;
import ch.zhaw.prometheus.agentdefs.study.*;
import ch.zhaw.prometheus.model.behaviour.BehaviourPlan;
import ch.zhaw.prometheus.model.event.Event;
import ch.zhaw.prometheus.model.coordination.CoordinationMemory;

class CareGameSignTest {
    final CareGameTest f=new CareGameTest();
    CareGameSignTest(){f.storage().put(StudyCoordinationUpdateAction.LEVEL,new JsonPrimitive("L3"));}
    JsonObject contract(int limit){var c=CareGameTest.contract(limit);c.getAsJsonObject("activity").addProperty("clueSign","THUMBS_UP");c.getAsJsonObject("activity").addProperty("acknowledgement","ACKNOWLEDGE");return c;}
    void propose(int limit){when(f.gateway.infer(any())).thenReturn(CareGameTest.update("PROPOSE",contract(limit)));f.say("Propose a game without starting.");}
    void start(){propose(3);f.start();}
    JsonObject release(){
        var scope=StudySigns.scope(f.storage());assertNotNull(scope);
        var p=new JsonObject();p.addProperty("signContext",scope.get("context").getAsString());p.addProperty("handPresent",false);p.addProperty("neutralFrames",2);p.addProperty("ts",Instant.now().toString());
        var game=CareGame.state(f.storage());
        if(game!=null)p.addProperty("ts",Instant.parse(game.get("acceptedAt").getAsString()).plusMillis(1).toString());
        StudySigns.release(f.storage(),p);return StudySigns.scope(f.storage());
    }
    JsonObject cue(String sign){
        var p=StudySigns.scope(f.storage()).deepCopy();p.remove("context");p.addProperty("sign",sign);p.addProperty("simulation",false);p.addProperty("source","study.browser.camera");
        p.addProperty("observationId",UUID.randomUUID().toString());p.addProperty("confidence",.9);p.addProperty("stabilityFrames",3);
        var gate=f.storage().get(StudySigns.KEY).getAsJsonObject();
        p.addProperty("ts",Instant.parse(gate.get("releasedAt").getAsString()).plusMillis(1).toString());return p;
    }
    BehaviourPlan send(JsonObject p){return BehaviourPlan.fromJson(f.agent.acknowledge(Event.observation(StudySigns.EVENT,"study-camera",p.toString()),f.runtime).getPayload());}
    @Test void freshSignGivesOneClueAndMovementHeldOrRepeatedSignCannotGiveAnother(){
        start();assertTrue(StudySigns.scope(f.storage()).get("captureId").isJsonNull());release();var p=cue("THUMBS_UP");
        var reply=send(p);assertTrue(reply.getSpeech().startsWith("Clue:"));assertEquals("ACKNOWLEDGE",reply.getNonVerbal().getAsJsonObject().get("gesture").getAsString());
        assertEquals(1,CareGame.state(f.storage()).get("cluesUsed").getAsInt());assertEquals("release_required",StudySigns.rejection(f.storage(),p,Instant.now()));
        send(p);assertEquals(1,CareGame.state(f.storage()).get("cluesUsed").getAsInt());
        release();var replay=cue("THUMBS_UP");replay.add("observationId",p.get("observationId"));assertEquals("duplicate_sign",StudySigns.rejection(f.storage(),replay,Instant.now()));
        assertEquals("ACKNOWLEDGE",send(cue("THUMBS_UP")).getNonVerbal().getAsJsonObject().get("gesture").getAsString());assertEquals(2,CareGame.state(f.storage()).get("cluesUsed").getAsInt());assertEquals(0,CareGame.state(f.storage()).get("spent").getAsInt());
    }
    @Test void wrongSignConsumesEdgeButNotBudgetAndCanRecoverAfterRelease(){
        start();release();var reply=send(cue("OPEN_PALM"));assertTrue(reply.getSpeech().contains("not our agreed"));assertNull(reply.getNonVerbal());
        assertEquals(0,CareGame.state(f.storage()).get("cluesUsed").getAsInt());assertTrue(StudySigns.scope(f.storage()).get("captureId").isJsonNull());
        release();assertTrue(send(cue("THUMBS_UP")).getSpeech().startsWith("Clue:"));
    }
    @Test void staleOrForeignRoundAndAcceptedRevisionAreRejected(){
        start();release();var p=cue("THUMBS_UP");
        p.addProperty("ts",Instant.now().minusSeconds(30).toString());assertEquals("stale_sign",StudySigns.rejection(f.storage(),p,Instant.now()));
        p=cue("THUMBS_UP");p.addProperty("round",UUID.randomUUID().toString());assertEquals("wrong_round",StudySigns.rejection(f.storage(),p,Instant.now()));
        var old=cue("THUMBS_UP");when(f.gateway.infer(any())).thenReturn(CareGameTest.update("REPLACE",contract(5)));f.say("Change the limit to five in total.");f.start();
        assertNotNull(StudySigns.rejection(f.storage(),old,Instant.now()));release();assertEquals("wrong_revision",StudySigns.rejection(f.storage(),old,Instant.now()));
    }
    @Test void demonstrationsDoNotCreateRoundsAndMovementRequiresExplicitRequest(){
        assertTrue(f.say("Can I try a hand sign before we agree to the game?").contains("Start camera"));
        release();var sign=send(cue("THUMBS_DOWN"));assertTrue(sign.getSpeech().contains("demonstration"));assertNull(CareGame.state(f.storage()));
        var movement=f.agent.acknowledge(Event.observation(Event.TYPE_USER_UTTERANCE,"user","Show me a nod"),f.runtime);
        assertEquals("ACKNOWLEDGE",BehaviourPlan.fromJson(movement.getPayload()).getNonVerbal().getAsJsonObject().get("gesture").getAsString());
        assertNull(CareGame.state(f.storage()));verifyNoInteractions(f.gateway);
    }
    @Test void typingAndClueRefusalPreserveRoundAndCloseCameraClueWindow(){
        start();var round=CareGame.state(f.storage()).get("roundId");f.say("Continue typing");assertNull(StudySigns.scope(f.storage()));
        assertEquals(round,CareGame.state(f.storage()).get("roundId"));f.say("Clue");assertEquals(1,CareGame.state(f.storage()).get("cluesUsed").getAsInt());
        f.say("No more clues");assertEquals(round,CareGame.state(f.storage()).get("roundId"));f.say("Clue");assertEquals(1,CareGame.state(f.storage()).get("cluesUsed").getAsInt());
    }
    @Test void levelOneNeverHasACameraGameWindow(){
        f.storage().put(StudyCoordinationUpdateAction.LEVEL,new JsonPrimitive("L1"));start();assertNull(StudySigns.scope(f.storage()));
    }
    @Test void unsupportedBeforeClueTimingIsClarifiedBeforeAnyProposal(){
        assertTrue(f.say("Please nod before giving a clue").contains("alongside"));
        assertFalse(f.storage().containsKey(CoordinationMemory.DRAFT));assertNull(CareGame.state(f.storage()));verifyNoInteractions(f.gateway);
    }
}
