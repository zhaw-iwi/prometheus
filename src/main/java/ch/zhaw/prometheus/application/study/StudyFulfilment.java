package ch.zhaw.prometheus.application.study;

import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import com.google.gson.JsonParser;
import ch.zhaw.prometheus.model.coordination.CareGameContract;

/** A conjunction of the assigned configuration and evidence from the final simulation only. */
final class StudyFulfilment {
    private StudyFulfilment(){}
    static String requirements(String level){
        return switch(level){case "L1"->"W";case "L2"->"WS";case "L3"->"WSM";default->throw new IllegalArgumentException("Unknown level");};
    }
    static String enabled(JsonNode terms,String required){
        StringBuilder termsPresent=new StringBuilder();
        if(terms.path("clues").asBoolean()){
            termsPresent.append("W");
            if(required.contains("S")&&terms.hasNonNull("clueSign")){
                termsPresent.append("S");
                if(required.contains("M")&&terms.hasNonNull("acknowledgement"))termsPresent.append("M");
            }
        }
        return termsPresent.toString();
    }
    static ObjectNode classify(String level,boolean finished,boolean noGame,boolean valid,String enabled,
                               Map<String,JsonNode> observed,boolean reconciled){
        var result=JsonNodeFactory.instance.objectNode();
        String required=requirements(level);
        result.put("basis","FINAL_ACCEPTANCE_AND_CONTROLLED_SIMULATION").put("required",required);
        if(valid)result.put("enabled",enabled);else result.putNull("enabled");
        var failures=result.putArray("unmet");var missing=result.putArray("unknown");
        if(finished&&noGame)failures.add("NO_AGREEMENT");
        else if(!valid)missing.add("FINAL_ACCEPTANCE");
        else for(var key:required.split(""))if(!enabled.contains(key))failures.add("MISSING_"+key);
        if(!reconciled)missing.add("RECORDING");
        var checks=new ArrayList<>(List.of("K1","K2","K3","K4","K5","K6","K7"));
        if(required.contains("S"))checks.add("S");
        if(required.contains("M"))checks.add("M");
        var criteria=result.putArray("criteria");int passed=0;
        for(String id:checks){
            JsonNode c=observed.get(id);
            boolean linked=c!=null&&!c.path("evidenceIds").isEmpty();
            String status=linked?c.path("status").asText():"UNKNOWN";
            if(status.equals("FAIL"))failures.add(id);
            else if(!status.equals("PASS")){missing.add(id);status="UNKNOWN";}
            else if(id.startsWith("K"))passed++;
            var row=criteria.addObject().put("id",id).put("status",status);
            if(c==null)row.put("reason","NO_FINAL_EVIDENCE").put("opportunity","NOT_TESTED").putArray("evidenceIds");
            else for(String key:List.of("reason","opportunity","evidenceIds","reviewId"))if(c.has(key))row.set(key,c.get(key));
        }
        return result.put("commonPassed",passed).put("outcome",!failures.isEmpty()?"UNMET":missing.isEmpty()?"DEMONSTRATED":"UNKNOWN");
    }
    static ObjectNode replay(JsonNode exported,Map<String,JsonNode> byId,JsonNode freeze,ArrayNode arena){
        var session=exported.path("session");
        var config=freeze.at("/data/configuration");
        if(!config.isObject())config=byId.values().stream().filter(r->"ASSESSMENT_REFERENCE".equals(r.path("kind").asText()))
                .map(r->r.path("data")).findFirst().orElse(NullNode.instance);
        String level=session.path("scenario").asText();
        var terms=config.at("/accepted/agreement/activity");var acceptance=config.path("acceptanceId");
        var accepted=byId.getOrDefault(acceptance.asText(),NullNode.instance);
        boolean valid=false;
        try{
            CareGameContract.parse(JsonParser.parseString(terms.toString()).getAsJsonObject());
            valid=acceptance.isTextual()&&"ACCEPTANCE".equals(accepted.path("kind").asText())&&accepted.path("data").equals(config.path("accepted"));
        }catch(RuntimeException invalidContract){ /* Missing or invalid evidence cannot establish a valid final agreement. */ }
        boolean matched=valid&&session.hasNonNull("postLockId")&&freeze.hasNonNull("id")&&session.path("finalEvaluation").asBoolean()
                &&StudyMaterials.VERSION.equals(session.path("materialsVersion").asText())
                &&StudyResearchContract.VERSION.equals(freeze.at("/data/evidenceRule").asText());
        var checks=new LinkedHashMap<String,JsonNode>();
        for(var entry:arena)if(matched&&entry.path("ordinal").asInt()==1&&entry.path("level").equals(session.path("scenario"))
                &&entry.path("primaryFreezeId").equals(freeze.path("id"))&&entry.path("postLockId").equals(session.path("postLockId"))
                &&entry.path("acceptanceId").equals(acceptance)&&entry.path("revision").equals(config.at("/accepted/revision"))
                &&StudyMaterials.CHALLENGE_PACK.equals(entry.path("challengePack").asText())
                &&StudyMaterials.RUBRIC.equals(entry.path("rubricVersion").asText())){
            for(var round:entry.path("encounters"))for(var c:round.path("criteria")){
                if(c.path("status").asText().equals("PASS")&&round.path("caseIds").isEmpty())continue;
                checks.put(c.path("id").asText(),c);
            }
        }
        var result=classify(level,config.isObject(),config.path("accepted").isNull(),valid,
                enabled(terms,requirements(level)),checks,exported.at("/manifest/recordingComplete").asBoolean());
        result.set("freezeId",session.get("primaryFreezeId"));
        result.set("acceptanceId",config.get("acceptanceId"));result.set("revision",config.path("accepted").get("revision"));
        return result;
    }
}
