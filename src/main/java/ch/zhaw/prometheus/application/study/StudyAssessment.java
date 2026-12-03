package ch.zhaw.prometheus.application.study;

import java.util.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;

/** Transparent descriptive scores; no model judge, imputation, or composite coordination scale. */
public final class StudyAssessment {
    private StudyAssessment(){}
    public static ObjectNode score(JsonNode exported){
        var json=new ObjectMapper();var result=json.createObjectNode();result.put("schema","hri-assessment-v1");
        result.put("understandingAssessment","OPEN_REFERENCE_MANUAL_CODING");
        var values=new HashMap<String,String>();for(var row:exported.path("answers"))values.put(row.path("item").asText(),row.path("value").asText());
        Double capabilities=rating(values.get("post.umux.capabilities")),ease=rating(values.get("post.umux.ease"));
        var umux=result.putObject("umuxLite");umux.put("source","https://doi.org/10.1145/2470654.2481287");
        umux.put("complete",capabilities!=null && ease!=null);
        if(capabilities==null || ease==null){umux.putNull("raw0to100");umux.putNull("regressionAdjusted2013");}
        else {double raw=(capabilities+ease-2)*100/12;umux.put("raw0to100",raw);umux.put("regressionAdjusted2013",.65*raw+22.9);}
        var items=new ArrayList<>(List.of("post.clarity","post.correction","post.control","post.effort"));
        boolean comparison=StudyMaterials.WORKFLOW_COMPARISON.equals(exported.at("/session/materialsVersion").asText());
        if(comparison)items.addAll(List.of("post.satisfaction","post.compliance"));
        var exploratory=result.putObject("exploratoryRatings");for(String id:items){
            Double score=rating(values.get(id));if(score==null)exploratory.putNull(id);else exploratory.put(id,score);
        }
        items.addAll(List.of("post.umux.capabilities","post.umux.ease"));
        var missing=result.putObject("missingness");for(String id:items){
            String value=values.get(id);if(rating(value)==null)missing.put(id,value==null?"NOT_SUBMITTED":value.isBlank()?"EMPTY":value);
        }
        var revision=new StudyRevision();
        var workflow=result.putObject("workflow");
        String arm=exported.at("/session/workflowCondition").asText("");
        boolean cue=false,display=false;
        int inspections=0,discussions=0,cancellations=0,typed=0,assisted=0,unreported=0,messages=0;
        var discussIds=new HashSet<String>();var assistedIds=new HashSet<String>();
        var operations=json.createArrayNode();
        for(var record:exported.path("records")){
            var data=record.path("data");
            String kind=record.path("kind").asText();
            if("NAVIGATION".equals(kind)){
                switch(data.path("type").asText()){
                    case "DISPLAY" -> display=true;
                    case "INSPECT" -> inspections++;
                    case "DISCUSS" -> {discussions++;discussIds.add(data.path("id").asText());}
                    case "CANCEL" -> cancellations++;
                    default -> {}
                }
            }
            if("TURN".equals(kind)){
                boolean previouslyProposed=revision.proposed;
                revision.observe(data);
                if(comparison && data.hasNonNull("entryRoute")){
                    messages++;
                    switch(data.path("entryRoute").asText()){
                        case "TYPED" -> typed++;
                        case "MAP" -> {assisted++;assistedIds.add(data.path("navigationId").asText());}
                        case "UNREPORTED" -> unreported++;
                        default -> {}
                    }
                    for(var entry:data.path("journal")){
                        var op=operations.addObject();
                        for(String field:List.of("requestId","turn","entryRoute","navigationId"))
                            if(data.has(field))op.set(field,data.get(field));
                        op.set("operation",entry.path("operation"));op.set("serverRecordedAt",record.path("serverRecordedAt"));
                    }
                }
                if(comparison && !previouslyProposed && revision.proposed){
                    workflow.put("participantMessagesToRevisedProposal",messages);
                    if(record.hasNonNull("serverRecordedAt") && exported.at("/session/consentedAt").isTextual())
                        workflow.put("secondsFromConsentToRevisedProposal",java.time.Duration.between(
                            java.time.Instant.parse(exported.at("/session/consentedAt").asText()),java.time.Instant.parse(record.path("serverRecordedAt").asText())).toSeconds());
                }
            }
            if("CLIENT".equals(record.path("kind").asText()) && "GUIDE_CUE".equals(data.path("type").asText()) && "revision".equals(data.path("code").asText())) cue=true;
        }
        workflow.put("display",!comparison?"NOT_INSTRUMENTED":"CONTROL".equals(arm)?"NOT_OFFERED":display?"DISPLAY_REPORTED":"NO_REPORT");
        if(comparison){
            workflow.put("condition",arm);workflow.put("inspections",inspections);workflow.put("discussions",discussions);
            workflow.put("cancellations",cancellations);workflow.put("typedMessages",typed);workflow.put("mapMessages",assisted);
            workflow.put("unreportedRouteMessages",unreported);assistedIds.removeAll(discussIds);
            workflow.put("unlinkedMapActions",assistedIds.size());workflow.set("committedOperations",operations);
        }
        var progress=revision.summary();
        progress.put("guideCue",cue?"DISPLAY_REPORTED":StudyMaterials.numberedGuide(exported.at("/session/materialsVersion").asText())?"NO_REPORT":"NOT_INSTRUMENTED");
        progress.put("questionnaireComplete",exported.path("answers").findValuesAsText("form").contains("post"));
        result.set("revision",progress);
        result.put("acceptedAgreements",exported.path("agreements").size());result.put("revisionAccepted",revision.accepted);
        result.put("agreementAssessmentApplicable",!exported.path("agreements").isEmpty());
        result.put("finishReason",exported.path("session").path("finishReason").asText("NOT_FINISHED"));
        return result;
    }
    private static Double rating(String value){return value!=null && value.matches("[1-7]")?Double.valueOf(value):null;}
}
