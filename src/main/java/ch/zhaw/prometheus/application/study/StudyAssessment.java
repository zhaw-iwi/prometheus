package ch.zhaw.prometheus.application.study;

import java.util.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;

/** Transparent descriptive scores; no model judge, imputation, or composite coordination scale. */
public final class StudyAssessment {
    private StudyAssessment(){}
    public static ObjectNode score(JsonNode exported){
        var json=new ObjectMapper();var result=json.createObjectNode();result.put("schema","hri-assessment-v3");
        result.put("understandingAssessment","OPEN_REFERENCE_MANUAL_CODING");
        var values=new HashMap<String,String>();for(var row:exported.path("answers"))values.put(row.path("item").asText(),row.path("value").asText());
        Double capabilities=rating(values.get("U1")),ease=rating(values.get("U2"));
        var umux=result.putObject("umuxLite");umux.put("source","https://doi.org/10.1145/2470654.2481287");
        umux.put("complete",capabilities!=null && ease!=null);
        if(capabilities==null || ease==null)umux.putNull("raw0to100");
        else umux.put("raw0to100",(capabilities+ease-2)*100/12);
        var items=new ArrayList<>(List.of("A1","A2","A3","A4","G1","G2","G3","G4","G5","G6","G7","E1"));
        mean(result,values,"usefulness",List.of("P1","P2","P3","P4"));
        mean(result,values,"intentionToReuse",List.of("I1","I2"));
        var exploratory=result.putObject("exploratoryRatings");for(String id:items){
            Double score=rating(values.get(id));if(score==null)exploratory.putNull(id);else exploratory.put(id,score);
        }
        items.addAll(List.of("U1","U2","P1","P2","P3","P4","I1","I2"));
        var missing=result.putObject("missingness");for(String id:items){
            String value=values.get(id);if(rating(value)==null)missing.put(id,value==null?"NOT_SUBMITTED":value.isBlank()?"EMPTY":value);
        }
        result.put("questionnaireComplete",exported.path("session").hasNonNull("postLockId"));
        result.set("primaryFreezeId",exported.path("session").path("primaryFreezeId"));
        result.put("acceptedAgreements",exported.path("agreements").size());
        result.put("agreementAssessmentApplicable",!exported.path("agreements").isEmpty());
        result.put("finishReason",exported.path("session").path("finishReason").asText("NOT_FINISHED"));
        var research=StudyReplay.replay(exported);
        result.set("research",research);
        var coverage=result.putObject("accountCoverage");
        for(String id:List.of("O1","O2")){
            String value=values.get(id);
            coverage.put(id,value==null?"NOT_SUBMITTED":value.isBlank()?"BLANK":"ANSWERED");
        }
        return result;
    }
    private static void mean(ObjectNode result,Map<String,String> values,String name,List<String> ids){
        double total=0;
        for(String id:ids){
            Double value=rating(values.get(id));
            if(value==null){result.putNull(name);return;}
            total+=value;
        }
        result.put(name,total/ids.size());
    }
    private static Double rating(String value){return value!=null && value.matches("[1-7]")?Double.valueOf(value):null;}
}
