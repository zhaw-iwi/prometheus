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

    static ObjectNode reconstruct(List<JsonNode> records,JsonNode freeze){
        var result=JsonNodeFactory.instance.objectNode();
        result.set("freezeId",freeze.path("id"));
        result.set("finalAcceptanceId",freeze.at("/data/configuration/acceptanceId"));
        var proposals=result.putArray("proposals");
        var commitments=result.putArray("commitments");
        var cues=result.putArray("promptIds");
        // A greeting, help request or capability question can precede the first instruction.
        // Retain all candidate turns for independent coding, without assigning an intent.
        var candidates=result.putArray("instructionCandidates");
        var observedTurns=result.putArray("observations");
        var delivered=new HashMap<String,List<JsonNode>>();
        for(var record:records)if(Set.of("DISPLAY","MOVEMENT").contains(record.path("kind").asText()))
            delivered.computeIfAbsent(record.at("/data/eventId").asText(),k->new ArrayList<>()).add(record.path("id"));
        var turns=new ArrayList<JsonNode>();
        var accepted=new HashMap<String,JsonNode>();
        for(var record:records){
            if(!StudyReplay.before(record,freeze))continue;
            switch(record.path("kind").asText()){
                case "TURN" -> turns.add(record);
                case "ACCEPTANCE" -> accepted.put(record.at("/data/requestId").asText(),record);
                case "CLIENT" -> {
                    if(Set.of("GUIDE_CUE","PROMPT_EXPOSURE","HELP").contains(record.at("/data/type").asText()))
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
            if((data.has("entryRoute") || data.path("inputType").asText().equals("obs.user_utterance"))
                    && !"STOP_BUTTON".equals(data.path("entryRoute").asText()))
                identify(candidates.addObject(),turn,data);
            var observation=observedTurns.addObject();identify(observation,turn,data);
            observation.set("inputType",data.path("inputType"));
            var receipts=observation.putArray("receiptIds");
            for(var id:observation.path("responseEventIds"))
                delivered.getOrDefault(id.asText(),List.of()).forEach(receipts::add);
            var operations=observation.putArray("operations");
            for(var op:data.path("journal"))operations.add(op.path("operation"));
            observation.putNull("acceptanceId");
            if(draft.hasNonNull("activity") && (pending==null || !lastDraft.equals(draft)
                    || !pending.path("revision").equals(data.path(TaskMemory.REVISION)))){
                pending=proposals.addObject();
                identify(pending,turn,data);
                pending.put("actor","AGENT");
                pending.set("revision",data.path(TaskMemory.REVISION));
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
                observation.set("acceptanceId",snapshot.path("id"));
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
            observation.set("acceptanceId",active.path("acceptanceId"));
            for(var op:data.path("journal")){
                String operation=op.path("operation").asText();
                if(!operation.startsWith("GAME_")&&!Set.of("SIGN_CLUE","STOP").contains(operation))continue;
                if(!active.hasNonNull("firstUseId"))active.set("firstUseId",turn.path("id"));
                var observations=(ObjectNode)active.path("firstObservation");
                if(!observations.has(operation))observations.set(operation,turn.path("id"));
            }
        }
        result.set("firstProposalId",proposals.isEmpty()?NullNode.instance:proposals.get(0).path("recordId"));
        result.set("pendingProposalId",pending==null?NullNode.instance:pending.path("recordId"));
        result.set("finishId",freeze.path("data").get("checkpointId"));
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
