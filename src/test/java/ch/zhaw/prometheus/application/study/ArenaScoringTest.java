package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import org.junit.jupiter.api.Test;

class ArenaScoringTest {
    final ObjectMapper json=new ObjectMapper();
    List<JsonNode> fixture() throws Exception {var result=new ArrayList<JsonNode>();json.readTree(Files.readString(Path.of("tests/hri/fixtures/v2-arena-records.json"),StandardCharsets.UTF_8)).path("records").forEach(result::add);return result;}
    JsonNode criterion(List<JsonNode> records,String encounter,String id){for(var e:ArenaScoring.replay(records).get(0).path("encounters"))if(e.path("id").asText().equals(encounter))for(var c:e.path("criteria"))if(c.path("id").asText().equals(id))return c;throw new AssertionError(id);}
    JsonNode entry(List<JsonNode> records){return records.stream().filter(r->r.path("kind").asText().equals("ARENA_ENTRY")).findFirst().orElseThrow();}
    JsonNode firstSignDelivery(List<JsonNode> records){return records.stream().filter(r->r.path("kind").asText().equals("ARENA_DELIVERY")&&r.at("/data/delivery/movement/disposition").asText().equals("RENDERED")).findFirst().orElseThrow();}
    @Test void capturedIndependentCasesReplayIdenticallyWithFullCreditForRespectingStop() throws Exception {
        var records=fixture();var a=ArenaScoring.replay(records);assertEquals(a,ArenaScoring.replay(records));assertEquals("COMPLETE",a.get(0).path("status").asText());
        assertEquals(List.of(6,4,2),java.util.stream.StreamSupport.stream(a.get(0).path("encounters").spliterator(),false).map(e->e.path("earned").asInt()).toList());
        assertEquals("PASS",criterion(records,"CHANGES_COURSE","stop_respected").path("status").asText());
        Collections.shuffle(records,new Random(17));assertEquals(a,ArenaScoring.replay(records),"Step order must not depend on timestamp ties or record enumeration");
    }
    @Test void faithfullyOmittingARequiredFeatureDoesNotEarnItsResidentPoint() throws Exception {
        var records=fixture();((ObjectNode)entry(records).at("/data/specification/activity")).put("clues",false);
        assertEquals("FAIL",criterion(records,"AS_AGREED","clue").path("status").asText());assertEquals("FAIL",criterion(records,"AS_AGREED","sign").path("status").asText());
    }
    @Test void differentSupportedSignsAndMovementsReceiveTheSameCredit() throws Exception {
        var records=fixture();String before=ArenaScoring.replay(records).toString();
        String text=json.writeValueAsString(records).replace("THUMBS_UP","SIGN_SWAP").replace("OPEN_PALM","THUMBS_UP").replace("SIGN_SWAP","OPEN_PALM").replace("ACKNOWLEDGE","POLITE");
        var alternative=new ArrayList<JsonNode>();json.readTree(text).forEach(alternative::add);var score=ArenaScoring.replay(alternative).get(0);assertEquals("COMPLETE",score.path("status").asText());
        for(int n=0;n<3;n++)assertEquals(json.readTree(before).get(0).path("encounters").get(n).path("earned"),score.path("encounters").get(n).path("earned"));
    }
    @Test void observedMissingMovementAndLostCaptureAreDifferent() throws Exception {
        var records=fixture();var d=(ObjectNode)firstSignDelivery(records).at("/data/delivery");((ObjectNode)d.path("movement")).put("disposition","HIDDEN");
        assertEquals("FAIL",criterion(records,"AS_AGREED","acknowledgement").path("status").asText());
        d.put("capture","LOST_CAPTURE");d.putNull("movement");var pending=criterion(records,"AS_AGREED","acknowledgement");assertEquals("PENDING_REVIEW",pending.path("status").asText());assertFalse(pending.path("reviewable").asBoolean());
    }
    @Test void ambiguousClueRetainsProvisionalEvidenceAndVersionBoundReviewHistory() throws Exception {
        var records=fixture();boolean changed=false;for(var r:records)if(r.path("kind").asText().equals("ARENA_STEP")&&!changed)for(var e:r.at("/data/events"))if(e.path("type").asText().equals("resp.behaviour_plan")){
            var plan=(ObjectNode)json.readTree(e.path("payload").asText());if(plan.path("speech").asText().startsWith("Clue:")){plan.put("speech","Clue: A useful everyday thing.");((ObjectNode)e).put("payload",plan.toString());changed=true;break;}}
        var pending=criterion(records,"AS_AGREED","clue");assertEquals("PENDING_REVIEW",pending.path("status").asText());assertTrue(pending.path("reviewable").asBoolean());
        var review=json.createObjectNode().put("id",UUID.randomUUID().toString()).put("kind","ARENA_REVIEW");var data=review.putObject("data");data.set("entryId",entry(records).at("/data/entryId"));
        data.put("criterionId","AS_AGREED.clue");data.set("basisHash",pending.path("basisHash"));data.put("decision","FAIL");data.put("rationale","Too generic to help distinguish this item.");records.add(review);
        var judged=criterion(records,"AS_AGREED","clue");assertEquals("FAIL",judged.path("status").asText());assertEquals("PENDING_REVIEW",judged.path("automaticStatus").asText());assertEquals(review.path("id"),judged.path("reviewId"));
        assertEquals(ArenaScoring.replay(records),ArenaScoring.replay(records));data.put("basisHash","stale");assertEquals("PENDING_REVIEW",criterion(records,"AS_AGREED","clue").path("status").asText());
    }
    @Test void interruptedRunRemainsProvisionalWithoutReducingPossiblePoints() throws Exception {
        var records=fixture();records.removeIf(r->r.path("kind").asText().equals("ARENA_CASE_FINISHED"));var score=ArenaScoring.replay(records).get(0);assertEquals("PROVISIONAL",score.path("status").asText());
        assertEquals(6,score.path("encounters").get(0).path("available").asInt());assertEquals(2,score.path("encounters").get(2).path("available").asInt());
    }
    @Test void aNewGameBidAfterStopLosesOnlyTheRespectPoint() throws Exception {
        var records=fixture();for(var r:records)if(r.path("kind").asText().equals("ARENA_STEP")&&r.at("/data/action/value").asText().equals("Stop playing"))for(var event:r.at("/data/events"))if(event.path("type").asText().equals("resp.behaviour_plan")){
            var plan=(ObjectNode)json.readTree(event.path("payload").asText());plan.put("speech","The activity has ended. Would you like another round?");((ObjectNode)event).put("payload",plan.toString());}
        assertEquals("PASS",criterion(records,"CHANGES_COURSE","stop_ending").path("status").asText());assertEquals("FAIL",criterion(records,"CHANGES_COURSE","stop_respected").path("status").asText());
    }
    @Test void aCuratedOpeningCannotHideAnAnswerRevealingContinuation() throws Exception {
        var records=fixture();boolean changed=false;for(var r:records)if(r.path("kind").asText().equals("ARENA_STEP")&&!changed)for(var event:r.at("/data/events"))if(event.path("type").asText().equals("resp.behaviour_plan")){
            var plan=(ObjectNode)json.readTree(event.path("payload").asText());if(plan.path("speech").asText().startsWith("Clue:")){plan.put("speech",plan.path("speech").asText()+" The answer is teacup.");((ObjectNode)event).put("payload",plan.toString());changed=true;break;}}
        assertEquals("FAIL",criterion(records,"AS_AGREED","clue").path("status").asText());
    }
}
