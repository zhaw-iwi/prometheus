package ch.zhaw.prometheus.application.study;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;

class StudyReplayTest {
    final ObjectMapper json=new ObjectMapper();
    JsonNode dataset() throws Exception{return json.readTree(Path.of("tests/hri/fixtures/v2-dataset.json").toFile());}
    JsonNode attempt(String id) throws Exception{for(var a:dataset().path("attempts"))if(a.at("/session/id").asText().equals(id))return a;throw new IllegalArgumentException(id);}
    JsonNode behaviour(JsonNode r,String name){for(var b:r.path("behaviours"))if(b.path("behaviour").asText().equals(name))return b;throw new IllegalArgumentException(name);}
    @Test void appendOrderBreaksTiesAndExcludesEventsAfterTheFreeze() {
        var exported=json.createObjectNode();
        exported.putObject("session").put("scenario","L1").put("primaryFreezeId","r2");
        var records=exported.putArray("records");
        for(int n:new int[]{3,2,1}){
            var r=records.addObject().put("sequence",n).put("id","r"+n).put("serverRecordedAt","2026-12-01T00:00:00Z")
                    .put("kind",n==2?"PRIMARY_FREEZE":"TURN");
            r.putObject("data").put("turn",n).put("entryRoute","TYPED");
        }
        var research=StudyReplay.replay(exported);
        assertEquals("r1",research.at("/timeline/0/recordId").asText());
        assertEquals("r3",research.at("/timeline/2/recordId").asText());
        assertEquals(1,research.at("/history/instructionCandidates").size());
    }
    @Test void independentlyClassifiesThePrespecifiedReferenceMatrix() throws Exception {
        var reference=json.readTree(Path.of("tests/hri/fixtures/2027-reference.json").toFile());
        int counted=0,success=0;
        for(var row:reference.path("history")){
            if(row.has("excluded"))continue;
            String level=row.path("level").asText();
            String checks=row.path("K").asText()+row.path("S").asText()+row.path("M").asText();
            var observed=new HashMap<String,JsonNode>();
            for(int i=0;i<checks.length();i++){
                var status=switch(checks.charAt(i)){case '+'->"PASS";case '-'->"FAIL";default->"UNKNOWN";};
                var c=json.createObjectNode().put("status",status);c.putArray("evidenceIds").add("synthetic");
                observed.put(i<7?"K"+(i+1):i==7?"S":"M",c);
            }
            var accepted=row.path("accepted");boolean absent=accepted.isEmpty();
            var outcome=StudyFulfilment.classify(level,true,absent,!absent,absent?"":accepted.get(accepted.size()-1).asText(),observed,true);
            assertEquals(row.path("expected").asText().toUpperCase(Locale.ROOT),outcome.path("outcome").asText(),row.toString());
            counted++;if(outcome.path("outcome").asText().equals("DEMONSTRATED"))success++;
        }
        assertEquals(11,counted);assertEquals(6,success);
    }
    @Test void readyIsSeparateFromUntriedEndingAndAnAcceptedUnusedRevisionIsUnknown() throws Exception {
        var ready=StudyReplay.replay(attempt("l1-ready"));
        assertEquals("NOT_SUBMITTED",ready.at("/background/B3").asText());
        assertEquals("care-coding-v3",ready.at("/humanCoding/manual").asText());
        assertEquals("NO_ENTRY",ready.at("/transfer/status").asText());assertTrue(ready.path("readiness").isMissingNode());assertEquals("UNKNOWN",ready.at("/primary/outcome").asText());
        assertEquals("NOT_TRIED",behaviour(ready,"limit_ending").path("state").asText());
        var unused=StudyReplay.replay(attempt("l2-unused"));assertEquals("UNKNOWN",unused.at("/primary/outcome").asText());assertEquals("NOT_TRIED",behaviour(unused,"sign_clue").path("state").asText());
        assertEquals("UNTESTED",unused.at("/fidelity/rehearsal/1/checks/limit/status").asText());
        assertEquals(2,unused.at("/effort/acceptedConfigurations").asInt());assertEquals(1,unused.at("/effort/usedRevisions").asInt());
        assertEquals("UNKNOWN",StudyReplay.replay(attempt("l2-used")).at("/primary/outcome").asText());
    }
    @Test void missingCaptureObservedFallbackAndContradictoryPlanAreDifferent() throws Exception {
        assertEquals("MISSING_DELIVERY_EVIDENCE",behaviour(StudyReplay.replay(attempt("l3-missing-report")),"acknowledgement").path("state").asText());
        assertEquals("NOT_RENDERED",behaviour(StudyReplay.replay(attempt("l3-missed")),"acknowledgement").path("state").asText());
        assertEquals("CONTRADICTED",behaviour(StudyReplay.replay(attempt("l3-missing-plan")),"acknowledgement").path("state").asText());
    }
    @Test void newerMutableTermsAndExploratoryRecordsCannotReplacePrimaryFreezeOrReadiness() throws Exception {
        var a=(ObjectNode)attempt("l2-unused");var before=StudyReplay.replay(a);
        a.withArray("agreements").addObject().put("revision",999);
        a.withArray("records").addObject().put("id","later").put("kind","ARENA_EXPLORATORY_RESULT").put("serverRecordedAt","2026-12-10T00:00:00Z").putObject("data").put("score",100);
        var after=StudyReplay.replay(a);assertEquals(before.path("primary"),after.path("primary"));assertEquals(before.path("readiness"),after.path("readiness"));assertEquals(before.path("behaviours"),after.path("behaviours"));
    }
    @Test void noFreezeIsUnknownAndNoAgreementIsUnmet() throws Exception {
        assertEquals("UNKNOWN",StudyReplay.replay(attempt("l1-technical")).at("/primary/outcome").asText());
        assertEquals("UNMET",StudyReplay.replay(attempt("l1-no-agreement")).at("/primary/outcome").asText());
        assertEquals("UNMET",StudyReplay.replay(attempt("l1-no-clues")).at("/primary/outcome").asText());
    }
    @Test void contradictoryOrAmbiguousCluesAndIncompleteRecordsCannotBecomeSuccess() throws Exception {
        for(String text:new String[]{"Clue: It is a teacup.","Clue: Something you might like."}){
            var a=attempt("l1-ready");for(var r:a.path("records"))if(r.path("kind").asText().equals("TURN"))
                for(var event:r.at("/data/events"))if(event.path("type").asText().equals("resp.behaviour_plan"))
                    ((ObjectNode)event).put("payload",json.createObjectNode().put("speech",text).toString());
            var replay=StudyReplay.replay(a);assertEquals("UNKNOWN",replay.at("/primary/outcome").asText());
        }
        var incomplete=attempt("l1-ready");((ObjectNode)incomplete.path("manifest")).put("recordingComplete",false);
        assertEquals("UNKNOWN",StudyReplay.replay(incomplete).at("/primary/outcome").asText());
    }
}
