package ch.zhaw.prometheus.application.study;

import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import ch.zhaw.prometheus.model.coordination.CoordinationMemory;
import ch.zhaw.prometheus.model.task.TaskMemory;

/** Restricted, pre-feedback observations. Only a coder can identify a request as a correction. */
final class StudyHistory {
    static final List<String> TERMS=List.of("limit","clues","clueCost","clueSign","acknowledgement","revealAtEnd");
    private StudyHistory(){}

    static ObjectNode reconstruct(List<JsonNode> records,JsonNode forms,JsonNode freeze){
        var result=JsonNodeFactory.instance.objectNode();
        result.set("freezeId",freeze.path("id"));
        result.set("finalAcceptanceId",freeze.at("/data/configuration/acceptanceId"));
        var proposals=result.putArray("proposals");
        var commitments=result.putArray("commitments");
        var cues=result.putArray("promptIds");
        var predictions=new HashMap<String,JsonNode>();
        for(var f:forms)predictions.put(f.path("kind").asText(),f.path("id"));
        var turns=new ArrayList<JsonNode>();
        var accepted=new HashMap<String,JsonNode>();
        for(var record:records){
            if(!StudyReplay.before(record,freeze))continue;
            switch(record.path("kind").asText()){
                case "TURN" -> turns.add(record);
                case "ACCEPTANCE" -> accepted.put(record.at("/data/requestId").asText(),record);
                case "CLIENT" -> {
                    if(Set.of("GUIDE_CUE","PROMPT_EXPOSURE").contains(record.at("/data/type").asText()))
                        cues.add(record.path("id"));
                }
            }
        }
        // Turn numbers disambiguate ties in server timestamps. A START increments
        // task.revision. A game action can increment it again without a new agreement.
        turns.sort(Comparator.comparingLong(t->t.at("/data/turn").asLong()));
        JsonNode lastDraft=NullNode.instance,lastTerms=NullNode.instance;
        ObjectNode pending=null,active=null;
        for(var turn:turns){
            var data=turn.path("data");
            var draft=data.path(CoordinationMemory.DRAFT);
            if(draft.hasNonNull("activity") && (pending==null || !lastDraft.equals(draft)
                    || !pending.path("revision").equals(data.path(TaskMemory.REVISION)))){
                pending=proposals.addObject();
                identify(pending,turn,data);
                pending.put("actor","AGENT");
                pending.set("revision",data.path(TaskMemory.REVISION));
                pending.set("predictionFormId",predictions.get("prediction."+data.path(TaskMemory.REVISION).asText()));
                pending.putNull("acceptanceId");
                changes(pending,lastDraft.path("activity"),draft.path("activity"));
                lastDraft=draft;
            }
            var snapshot=accepted.get(data.path("requestId").asText());
            if(snapshot!=null){
                var agreement=snapshot.at("/data/agreement");
                active=commitments.addObject();
                identify(active,turn,data);
                active.put("actor","PARTICIPANT");
                active.set("acceptanceId",snapshot.path("id"));
                active.set("revision",snapshot.at("/data/revision"));
                active.putNull("proposalId");
                if(pending!=null && lastDraft.equals(agreement)){
                    pending.set("acceptanceId",snapshot.path("id"));
                    active.set("proposalId",pending.path("recordId"));
                }
                pending=null;
                changes(active,lastTerms,agreement.path("activity"));
                lastTerms=agreement.path("activity");
                active.putNull("firstUseId");
                active.putObject("firstObservation");
                continue;
            }
            if(!draft.isObject())pending=null;
            if(active==null || !data.at("/study.careGame/agreementRevision").equals(active.path("revision")))continue;
            for(var op:data.path("journal")){
                String operation=op.path("operation").asText();
                if(!operation.startsWith("GAME_")&&!Set.of("SIGN_CLUE","STOP").contains(operation))continue;
                if(!active.hasNonNull("firstUseId"))active.set("firstUseId",turn.path("id"));
                var observations=(ObjectNode)active.path("firstObservation");
                if(!observations.has(operation))observations.set(operation,turn.path("id"));
            }
        }
        return result;
    }

    private static void identify(ObjectNode row,JsonNode turn,JsonNode data){
        row.set("recordId",turn.path("id"));
        for(String key:List.of("turn","requestId","inputEventId"))row.set(key,data.path(key));
        var events=row.putArray("responseEventIds");
        for(var e:data.path("events"))if(e.path("type").asText().equals("resp.behaviour_plan"))events.add(e.path("id"));
    }

    private static void changes(ObjectNode row,JsonNode previous,JsonNode current){
        row.set("terms",current);
        var changes=row.putObject("changes");
        for(String key:TERMS){
            if(previous.isObject() && Objects.equals(previous.get(key),current.get(key)))continue;
            var delta=changes.putObject(key);
            delta.set("from",previous.get(key));
            delta.set("to",current.get(key));
        }
    }
}
