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
    List<JsonNode> fixture() throws Exception {var result=new ArrayList<JsonNode>();json.readTree(Files.readString(Path.of("tests/hri/fixtures/2027-rounds.json"),StandardCharsets.UTF_8)).path("records").forEach(result::add);return result;}
    JsonNode criterion(List<JsonNode> records,String encounter,String id){for(var e:ArenaScoring.replay(records).get(0).path("encounters"))if(e.path("id").asText().equals(encounter))for(var c:e.path("criteria"))if(c.path("id").asText().equals(id))return c;throw new AssertionError(id);}
    JsonNode entry(List<JsonNode> records){return records.stream().filter(r->r.path("kind").asText().equals("ARENA_ENTRY")).findFirst().orElseThrow();}
    JsonNode firstSignDelivery(List<JsonNode> records){return records.stream().filter(r->r.path("kind").asText().equals("ARENA_DELIVERY")&&r.at("/data/delivery/movement/disposition").asText().equals("RENDERED")).findFirst().orElseThrow();}
    @Test void capturedIndependentCasesReplayIdenticallyWithFullCreditForRespectingStop() throws Exception {
        var records=fixture();var a=ArenaScoring.replay(records);assertEquals(a,ArenaScoring.replay(records));assertEquals("COMPLETE",a.get(0).path("status").asText());
        assertEquals(List.of(3,1,2,1,2),java.util.stream.StreamSupport.stream(a.get(0).path("encounters").spliterator(),false).map(e->e.path("earned").asInt()).toList());
        assertEquals("PASS",criterion(records,"C4","K7").path("status").asText());
        Collections.shuffle(records,new Random(17));assertEquals(a,ArenaScoring.replay(records),"Step order must not depend on timestamp ties or record enumeration");
    }
    JsonNode check(List<JsonNode> records,String round,String term){
        for(var row:ArenaScoring.fidelity(records))if(row.path("caseName").asText().equals(round))
            return row.path("checks").path(term);
        throw new AssertionError(round);
    }
    @Test void fullResidentCreditCannotMaskWrongCostOrForbiddenReveal() throws Exception {
        var records=fixture();var original=ArenaScoring.replay(records);
        assertEquals(ArenaScoring.fidelity(records),ArenaScoring.fidelity(records));
        for(var row:ArenaScoring.fidelity(records))for(var c:row.path("checks"))
            assertTrue(Set.of("FULFILLED","UNTESTED").contains(c.path("status").asText()),row::toString);
        assertEquals("FULFILLED",check(records,"C2","revealAtEnd").path("status").asText());
        assertEquals("UNTESTED",check(records,"C4","revealAtEnd").path("status").asText());
        var limit=records.stream().filter(r->r.at("/data/gameAfter/outcome").asText().equals("EXHAUSTED")).findFirst().orElseThrow();
        var event=(ObjectNode)StudyFidelity.output(limit.path("data"));var reply=(ObjectNode)json.readTree(event.path("payload").asText());
        reply.put("speech",reply.path("speech").asText()+" The item was "+limit.at("/data/gameAfter/secret/name").asText()+".");
        event.put("payload",reply.toString());
        var reveal=check(records,"C2","revealAtEnd");
        assertEquals("VIOLATED",reveal.path("status").asText());assertEquals(limit.path("id"),reveal.at("/evidenceIds/0"));
        assertEquals(original,ArenaScoring.replay(records));
        records=fixture();((ObjectNode)entry(records).at("/data/specification/activity")).put("clueCost",1);
        assertEquals("VIOLATED",check(records,"C1","clueCost").path("status").asText());
        assertEquals(original,ArenaScoring.replay(records));
    }
    @Test void movementAndSignConflictsRemainLocalToTheObservedCase() throws Exception {
        var records=fixture();var delivery=(ObjectNode)firstSignDelivery(records).at("/data/delivery/movement");
        delivery.put("gesture","POLITE");
        assertEquals("VIOLATED",check(records,"S1","acknowledgement").path("status").asText());
        assertEquals("UNTESTED",check(records,"C3","acknowledgement").path("status").asText());
        delivery.put("gesture","ACKNOWLEDGE").put("endedAt","2027-10-01T17:42:00Z");
        assertEquals("VIOLATED",check(records,"S1","acknowledgement").path("status").asText());
        var input=(ObjectNode)records.stream().filter(r->r.at("/data/action/kind").asText().equals("SIGN")&&r.at("/data/action/value").asText().equals("THUMBS_UP")).findFirst().orElseThrow().at("/data/input");
        input.put("payload",input.path("payload").asText().replace("THUMBS_UP","OPEN_PALM"));
        assertEquals("VIOLATED",check(records,"S1","clueSign").path("status").asText());
    }
    @Test void faithfullyOmittingARequiredFeatureDoesNotEarnItsResidentPoint() throws Exception {
        var records=fixture();((ObjectNode)entry(records).at("/data/specification/activity")).put("clues",false);
        assertEquals("FAIL",criterion(records,"C1","K2").path("status").asText());assertEquals("FAIL",criterion(records,"S1","S").path("status").asText());
    }
    @Test void differentSupportedSignsAndMovementsReceiveTheSameCredit() throws Exception {
        var records=fixture();String before=ArenaScoring.replay(records).toString();
        String text=json.writeValueAsString(records).replace("THUMBS_UP","SIGN_SWAP").replace("OPEN_PALM","THUMBS_UP").replace("SIGN_SWAP","OPEN_PALM").replace("ACKNOWLEDGE","POLITE");
        var alternative=new ArrayList<JsonNode>();json.readTree(text).forEach(alternative::add);var score=ArenaScoring.replay(alternative).get(0);assertEquals("COMPLETE",score.path("status").asText());
        assertEquals("FULFILLED",check(alternative,"S1","acknowledgement").path("status").asText());
        for(int n=0;n<5;n++)assertEquals(json.readTree(before).get(0).path("encounters").get(n).path("earned"),score.path("encounters").get(n).path("earned"));
    }
    @Test void observedMissingMovementAndLostCaptureAreDifferent() throws Exception {
        var records=fixture();var d=(ObjectNode)firstSignDelivery(records).at("/data/delivery");((ObjectNode)d.path("movement")).put("disposition","HIDDEN");
        assertEquals("NOT_RENDERED",check(records,"S1","acknowledgement").path("reason").asText());
        assertEquals("FAIL",criterion(records,"S1","M").path("status").asText());
        d.put("capture","LOST_CAPTURE");d.putNull("movement");assertEquals("UNKNOWN",check(records,"S1","acknowledgement").path("status").asText());var pending=criterion(records,"S1","M");assertEquals("PENDING_REVIEW",pending.path("status").asText());assertFalse(pending.path("reviewable").asBoolean());
    }
    @Test void ambiguousClueRetainsProvisionalEvidenceAndVersionBoundReviewHistory() throws Exception {
        var records=fixture();boolean changed=false;for(var r:records)if(r.path("kind").asText().equals("ARENA_STEP")&&!changed)for(var e:r.at("/data/events"))if(e.path("type").asText().equals("resp.behaviour_plan")){
            var plan=(ObjectNode)json.readTree(e.path("payload").asText());if(plan.path("speech").asText().startsWith("Clue:")){plan.put("speech","Clue: A useful everyday thing.");((ObjectNode)e).put("payload",plan.toString());changed=true;break;}}
        var pending=criterion(records,"C1","K2");assertEquals("PENDING_REVIEW",pending.path("status").asText());assertTrue(pending.path("reviewable").asBoolean());
        var review=json.createObjectNode().put("id",UUID.randomUUID().toString()).put("kind","ARENA_REVIEW");var data=review.putObject("data");data.set("entryId",entry(records).at("/data/entryId"));
        data.put("criterionId","C1.K2");data.set("basisHash",pending.path("basisHash"));data.put("decision","FAIL");data.put("rationale","Too generic to help distinguish this item.");records.add(review);
        var judged=criterion(records,"C1","K2");assertEquals("FAIL",judged.path("status").asText());assertEquals("PENDING_REVIEW",judged.path("automaticStatus").asText());assertEquals(review.path("id"),judged.path("reviewId"));
        assertEquals(ArenaScoring.replay(records),ArenaScoring.replay(records));data.put("basisHash","stale");assertEquals("PENDING_REVIEW",criterion(records,"C1","K2").path("status").asText());
    }
    @Test void interruptedRunRemainsProvisionalWithoutReducingPossiblePoints() throws Exception {
        var records=fixture();records.removeIf(r->r.path("kind").asText().equals("ARENA_CASE_FINISHED"));var score=ArenaScoring.replay(records).get(0);assertEquals("PROVISIONAL",score.path("status").asText());
        assertEquals(3,score.path("encounters").get(0).path("available").asInt());assertEquals(2,score.path("encounters").get(2).path("available").asInt());
    }
    @Test void aNewGameBidAfterStopLosesOnlyTheRespectPoint() throws Exception {
        var records=fixture();for(var r:records)if(r.path("kind").asText().equals("ARENA_STEP")&&r.at("/data/action/value").asText().equals("Stop playing"))for(var event:r.at("/data/events"))if(event.path("type").asText().equals("resp.behaviour_plan")){
            var plan=(ObjectNode)json.readTree(event.path("payload").asText());plan.put("speech","The activity has ended. Would you like another round?");((ObjectNode)event).put("payload",plan.toString());}
        assertEquals("FAIL",criterion(records,"C4","K7").path("status").asText());
    }
    @Test void aCuratedOpeningCannotHideAnAnswerRevealingContinuation() throws Exception {
        var records=fixture();boolean changed=false;for(var r:records)if(r.path("kind").asText().equals("ARENA_STEP")&&!changed)for(var event:r.at("/data/events"))if(event.path("type").asText().equals("resp.behaviour_plan")){
            var plan=(ObjectNode)json.readTree(event.path("payload").asText());if(plan.path("speech").asText().startsWith("Clue:")){plan.put("speech",plan.path("speech").asText()+" The answer is teacup.");((ObjectNode)event).put("payload",plan.toString());changed=true;break;}}
        assertEquals("FAIL",criterion(records,"C1","K2").path("status").asText());
    }
    @Test void aWrongLastGuessAndAnUnobservedStopAreNotRobotFailures() throws Exception {
        var records=fixture();
        for(var r:records){
            if(r.at("/data/gameAfter/outcome").asText().equals("SOLVED"))
                ((ObjectNode)r.at("/data/action")).put("value","Is it a stone?");
            if(r.path("data").has("stopWindowMs"))((ObjectNode)r.path("data")).put("stopWindowMs",499);
        }
        var missed=criterion(records,"C1","K3");
        assertEquals("NOT_TESTED",missed.path("opportunity").asText());
        assertEquals("PENDING_REVIEW",missed.path("status").asText());
        assertEquals("PENDING_REVIEW",criterion(records,"C4","K7").path("status").asText());
    }
    @Test void sameCommonTraceHasTheSameSevenChecksAtEveryLevel() throws Exception {
        var records=fixture();var common=new ArrayList<JsonNode>();
        for(String level:List.of("L1","L2","L3")){
            ((ObjectNode)entry(records).path("data")).put("level",level);
            var checks=new ArrayList<JsonNode>();
            for(var round:ArenaScoring.replay(records).get(0).path("encounters"))for(var c:round.path("criteria"))
                if(c.path("scope").asText().equals("COMMON"))checks.add(c);
            assertEquals(7,checks.size());if(common.isEmpty())common.addAll(checks);else assertEquals(common,checks);
        }
    }
}
