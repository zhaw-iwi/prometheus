package ch.zhaw.prometheus.application.study;

import java.time.*;
import java.util.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.google.gson.JsonParser;
import ch.zhaw.prometheus.model.coordination.CareGameContract;
import ch.zhaw.prometheus.model.guessing.GuessingCards;

/** Pure replay of restricted records. No inference, current agent state or participant intention enters the result. */
public final class StudyReplay {
    private static final ObjectMapper JSON=new ObjectMapper();
    private StudyReplay(){}
    public static ObjectNode replay(JsonNode exported){
        var result=JSON.createObjectNode();result.put("schema","hri-replay-v3");result.put("evidenceRule",StudyResearchContract.VERSION);
        var session=exported.path("session");String level=session.path("scenario").asText();
        var records=new ArrayList<JsonNode>();exported.path("records").forEach(records::add);
        if(records.stream().allMatch(r->r.path("sequence").isIntegralNumber()))
            records.sort(Comparator.comparingLong(r->r.path("sequence").asLong()));
        var byId=new HashMap<String,JsonNode>();var displays=new HashMap<String,JsonNode>();var movements=new HashMap<String,JsonNode>();
        for(var r:records){byId.put(r.path("id").asText(),r);if(r.path("kind").asText().equals("DISPLAY"))displays.put(r.at("/data/eventId").asText(),r);
            if(r.path("kind").asText().equals("MOVEMENT"))movements.put(r.at("/data/eventId").asText(),r);}
        JsonNode freeze=byId.getOrDefault(session.path("primaryFreezeId").asText(),JSON.nullNode());
        JsonNode frozen=freeze.at("/data/configuration/accepted"),terms=frozen.at("/agreement/activity");
        var primary=result.putObject("primary");primary.set("freezeId",session.path("primaryFreezeId"));
        primary.set("acceptanceId",freeze.at("/data/configuration/acceptanceId"));primary.set("revision",frozen.path("revision"));
        var criteria=primary.putArray("criteria");
        boolean valid=false;try{CareGameContract.parse(JsonParser.parseString(terms.toString()).getAsJsonObject());valid=true;}catch(RuntimeException ignored){}
        String core=freeze.isNull()?"UNKNOWN":frozen.isNull()||frozen.isMissingNode()?"FAIL":valid?"PASS":"FAIL";
        // The material freezes the evidence rule and executor used for contract inspection.
        boolean known=records.stream().anyMatch(r->r.path("kind").asText().equals("METADATA")
                && r.at("/data/capabilities/evidenceRule").asText().equals(StudyResearchContract.VERSION)
                && r.at("/data/capabilities/executorVersion").asText().equals(StudyResearchContract.EXECUTOR));
        if(core.equals("PASS")&&!known)core="UNKNOWN";
        criterion(criteria,"core",core,freeze.isNull()?"CONFIGURATION_NOT_FROZEN":!valid?"NO_SUPPORTED_ACCEPTED_GAME":known?"SUPPORTED_EXECUTOR_CONTRACT":"EXECUTOR_EVIDENCE_RULE_UNKNOWN",freeze);
        criterion(criteria,"recording",exported.at("/manifest/recordingComplete").asBoolean()?"PASS":"UNKNOWN","COMMITTED_RECORD_RECONCILIATION",JSON.nullNode());
        var behaviours=result.putArray("behaviours");
        var matching=new ArrayList<JsonNode>();
        for(var r:records)if(r.path("kind").asText().equals("TURN")&&valid
                && r.at("/data/study.careGame/agreementRevision").equals(frozen.path("revision"))
                && before(r,freeze))matching.add(r);
        var clue=behaviour(behaviours,"requested_clue",matching,"GAME_CLUE",displays,null);
        var sign=behaviour(behaviours,"sign_clue",matching,"SIGN_CLUE",displays,null);
        behaviour(behaviours,"truthful_answer",matching,"GAME_QUESTION",displays,null);
        behaviour(behaviours,"correct_ending",matching,"GAME_GUESS",displays,"SOLVED");
        behaviour(behaviours,"limit_ending",matching,null,displays,"EXHAUSTED");
        behaviour(behaviours,"stop",matching,"STOP",displays,"STOPPED");
        behaviour(behaviours,"repair",matching,"GAME_UNCLEAR",displays,null);
        behaviour(behaviours,"typed_switch",matching,"GAME_TYPE",displays,null);
        behaviour(behaviours,"clue_decline",matching,"GAME_DECLINE_CLUES",displays,null);
        criterion(criteria,"clues",!valid?"UNKNOWN":!terms.path("clues").asBoolean()?"FAIL":status(clue),
                !terms.path("clues").asBoolean()?"CLUES_NOT_CONFIGURED":clue.path("state").asText(),clue);
        if(Set.of("L2","L3").contains(level))criterion(criteria,"sign",!valid?"UNKNOWN":!terms.hasNonNull("clueSign")?"FAIL":status(sign),
                !terms.hasNonNull("clueSign")?"SIGN_NOT_CONFIGURED":sign.path("state").asText(),sign);
        var movement=behaviours.addObject();movement.put("behaviour","acknowledgement");movement.put("state","NOT_TRIED");var refs=movement.putArray("evidenceIds");
        for(var turn:matching)if(operation(turn,"SIGN_CLUE"))for(var event:turn.at("/data/events"))if(event.path("type").asText().equals("resp.behaviour_plan")){
            if(!displays.containsKey(event.path("id").asText())){if(movement.path("state").asText().equals("NOT_TRIED"))movement.put("state","MISSING_DELIVERY_EVIDENCE");continue;}
            var plan=parse(event.path("payload").asText());var report=movements.get(event.path("id").asText());
            if(terms.hasNonNull("acknowledgement")&&!terms.path("acknowledgement").equals(plan.at("/nonVerbal/gesture"))){movement.put("state","CONTRADICTED");refs.add(turn.path("id"));break;}
            if(movement.path("state").asText().equals("CONTRADICTED"))continue;
            if(report!=null&&report.at("/data/disposition").asText().equals("RENDERED")){movement.put("state","CONFIRMED");refs.add(report.path("id"));}
            else if(!movement.path("state").asText().equals("CONFIRMED")){movement.put("state",report==null?"MISSING_DELIVERY_EVIDENCE":"NOT_RENDERED");if(report!=null)refs.add(report.path("id"));}
        }
        if(level.equals("L3"))criterion(criteria,"acknowledgement",!valid?"UNKNOWN":!terms.hasNonNull("acknowledgement")?"FAIL":status(movement),
                !terms.hasNonNull("acknowledgement")?"MOVEMENT_NOT_CONFIGURED":movement.path("state").asText(),movement);
        for(var b:behaviours){String name=b.path("behaviour").asText();boolean promised=switch(name){
            case "requested_clue"->terms.path("clues").asBoolean();case "sign_clue"->terms.hasNonNull("clueSign");
            case "acknowledgement"->terms.hasNonNull("acknowledgement");default->valid;};
            ((ObjectNode)b).put("promised",promised);if(!promised)((ObjectNode)b).put("state","NOT_CONFIGURED");
        }
        String outcome="SUCCESS";for(var c:criteria){if(c.path("status").asText().equals("FAIL")){outcome="NONFULFILLMENT";break;}if(c.path("status").asText().equals("UNKNOWN"))outcome="UNKNOWN";}
        primary.put("outcome",outcome);primary.put("basis","FROZEN_CONFIGURATION_AND_REHEARSAL");
        result.set("preArenaPrimary",primary.deepCopy());
        var fidelity=result.putObject("fidelity");fidelity.put("version",StudyFidelity.VERSION);
        fidelity.set("rehearsal",StudyFidelity.rehearsal(records,freeze,displays,movements));
        fidelity.set("arena",ArenaScoring.fidelity(records));
        var arena=ArenaScoring.replay(records);result.set("arena",arena);
        var history=StudyHistory.reconstruct(records,freeze);
        result.set("history",history);
        result.set("transfer",StudyTransfer.compare(records,freeze,session,arena,history));
        var ambiguousTargets=new HashSet<String>();
        for(var entry:arena)if(entry.path("ordinal").asInt()==1&&entry.path("primaryFreezeId").equals(session.path("primaryFreezeId"))
                &&entry.path("acceptanceId").equals(primary.path("acceptanceId"))&&entry.path("revision").equals(frozen.path("revision"))){
            for(var encounter:entry.path("encounters"))for(var c:encounter.path("criteria")){
                String target=switch(c.path("id").asText()){case "clue"->"clues";case "sign","held_sign"->"sign";case "acknowledgement"->"acknowledgement";default->"core";};
                for(var existing:criteria)if(existing.path("id").asText().equals(target)){
                    String state=c.path("status").asText(),old=existing.path("status").asText();
                    boolean ambiguous=c.path("reviewable").asBoolean()&&state.equals("PENDING_REVIEW");if(ambiguous)ambiguousTargets.add(target);
                    boolean decisive=state.equals("FAIL")||state.equals("PASS")&&old.equals("UNKNOWN")&&!ambiguousTargets.contains(target)||ambiguous&&!old.equals("FAIL");
                    if(decisive){var mutable=(ObjectNode)existing;mutable.put("status",state.equals("PENDING_REVIEW")?"UNKNOWN":state);mutable.put("reason","FIRST_ENTRY_"+encounter.path("id").asText()+"_"+c.path("id").asText());
                        var evidence=(ArrayNode)mutable.path("evidenceIds");for(var ref:c.path("evidenceIds"))if(!contains(evidence,ref.asText()))evidence.add(ref);if(c.has("reviewId")&&!contains(evidence,c.path("reviewId").asText()))evidence.add(c.path("reviewId"));}
                }
            }
            primary.put("basis","FROZEN_CONFIGURATION_REHEARSAL_AND_FIRST_ENTRY");
        }
        String finalOutcome="SUCCESS";for(var c:criteria){if(c.path("status").asText().equals("FAIL")){finalOutcome="NONFULFILLMENT";break;}if(c.path("status").asText().equals("UNKNOWN"))finalOutcome="UNKNOWN";}primary.put("outcome",finalOutcome);
        result.set("readiness",freeze.at("/data/readiness/A4"));
        var background=result.putObject("background");
        for(String key:List.of("B1","B2","B3","B4","B5","B6"))
            background.put(key,answer(exported,key,"NOT_SUBMITTED"));
        result.put("confidence",answer(exported,"A3","NOT_SUBMITTED"));
        effort(result,records,session,freeze);timeline(result,records,exported.path("requests"));
        var coding=result.putObject("humanCoding");coding.put("state","PENDING_INDEPENDENT_CODING");coding.put("manual","care-coding-v2");
        coding.put("rule","Compare communicated requirements, explicit alternatives, restatement, accepted snapshots and private understanding separately. An unspoken private preference is not a communicated requirement.");
        for(String coder:List.of("firstCoder","secondCoder","adjudicated")){
            var blank=coding.putObject(coder);
            for(String field:List.of("fidelityToCommunicatedRequirements","understanding","spontaneousOrPrompted","repairOpportunity","correctionChangedLaterBehaviour","rationale"))blank.putNull(field);
            blank.putArray("evidenceIds");blank.putArray("requirements");
        }
        return result;
    }
    private static String answer(JsonNode e,String item,String fallback){for(var row:e.path("answers"))if(row.path("item").asText().equals(item))return row.path("value").asText();return fallback;}
    private static boolean contains(JsonNode values,String text){for(var value:values)if(value.asText().equals(text))return true;return false;}
    private static String status(JsonNode behaviour){return switch(behaviour.path("state").asText()){case "CONFIRMED"->"PASS";case "CONTRADICTED"->"FAIL";default->"UNKNOWN";};}
    private static void criterion(ArrayNode list,String id,String status,String reason,JsonNode evidence){
        var row=list.addObject();row.put("id",id);row.put("status",status);row.put("reason",reason);var refs=row.putArray("evidenceIds");
        if(evidence.has("evidenceIds"))refs.addAll((ArrayNode)evidence.path("evidenceIds"));else if(evidence.has("id"))refs.add(evidence.path("id"));
    }
    static boolean before(JsonNode record,JsonNode freeze){if(freeze.isNull())return true;
        if(record.path("sequence").isIntegralNumber()&&freeze.path("sequence").isIntegralNumber())
            return record.path("sequence").asLong()<=freeze.path("sequence").asLong();
        try{return !Instant.parse(record.path("serverRecordedAt").asText()).isAfter(Instant.parse(freeze.path("serverRecordedAt").asText()));}catch(RuntimeException invalid){return false;}}
    private static boolean operation(JsonNode turn,String operation){for(var row:turn.at("/data/journal"))if(row.path("operation").asText().equals(operation))return true;return false;}
    private static ObjectNode behaviour(ArrayNode list,String name,List<JsonNode> turns,String op,Map<String,JsonNode> displays,String ending){
        var result=list.addObject();result.put("behaviour",name);result.put("state","NOT_TRIED");var ids=result.putArray("evidenceIds");
        for(var turn:turns)if((op==null||operation(turn,op))&&(ending==null||turn.at("/data/study.careGame/outcome").asText().equals(ending))){
            // CLUE can be refused/exhausted; only a canonical delivered clue establishes usability.
            boolean delivered=false,produced=false;
            for(var event:turn.at("/data/events"))if(event.path("type").asText().equals("resp.behaviour_plan")){
                String speech=parse(event.path("payload").asText()).path("speech").asText();if(speech.isBlank()||name.endsWith("clue")&&!speech.startsWith("Clue: "))continue;
                produced=true;if(displays.containsKey(event.path("id").asText())){
                    if(name.endsWith("clue")){
                        String card=turn.at("/data/study.careGame/secret/name").asText();int used=turn.at("/data/study.careGame/cluesUsed").asInt();
                        try{
                            if(!speech.startsWith("Clue: "+GuessingCards.clue(card,used-1))){
                                issue(result,GuessingCards.names(card,speech)?"CONTRADICTED":"PENDING_REVIEW");ids.add(turn.path("id"));continue;
                            }
                        }catch(RuntimeException missing){issue(result,"MISSING_TASK_EVIDENCE");ids.add(turn.path("id"));continue;}
                    }
                    delivered=true;ids.add(displays.get(event.path("id").asText()).path("id"));
                }
            }
            if(produced){ids.add(turn.path("id"));String current=result.path("state").asText();
                if(delivered&&!Set.of("CONTRADICTED","PENDING_REVIEW","MISSING_TASK_EVIDENCE").contains(current))result.put("state","CONFIRMED");
                else if(current.equals("NOT_TRIED"))result.put("state","MISSING_DELIVERY_EVIDENCE");}
        }return result;
    }
    private static void issue(ObjectNode result,String state){
        String current=result.path("state").asText();if(current.equals("CONTRADICTED"))return;
        if(current.equals("PENDING_REVIEW")&&!state.equals("CONTRADICTED"))return;result.put("state",state);
    }
    private static void effort(ObjectNode result,List<JsonNode> records,JsonNode session,JsonNode freeze){
        var e=result.putObject("effort");int typed=0,visual=0,acceptances=0,demos=0,help=0,assistance=0,guide=0;JsonNode firstAgreement=null,firstUsable=null,firstUse=null;
        var revisions=new HashSet<String>();
        for(var r:records){if(!before(r,freeze))continue;String kind=r.path("kind").asText();
            if(kind.equals("ACCEPTANCE")){acceptances++;if(firstAgreement==null)firstAgreement=r;
                var terms=r.at("/data/agreement/activity");String level=session.path("scenario").asText();
                if(firstUsable==null&&terms.path("clues").asBoolean()&&(level.equals("L1")||terms.hasNonNull("clueSign"))&&(!level.equals("L3")||terms.hasNonNull("acknowledgement")))firstUsable=r;
            }
            if(kind.equals("ASSISTANCE"))assistance++;
            if(kind.equals("CLIENT")){if(r.at("/data/type").asText().equals("HELP"))help++;if(r.at("/data/type").asText().equals("GUIDE_CUE"))guide++;}
            if(kind.equals("TURN")){
                boolean user=false;for(var event:r.at("/data/events"))if(event.path("type").asText().equals("obs.user_utterance"))user=true;
                if(user)typed++;else visual++;
                if(operation(r,"SIGN_DEMONSTRATION")||operation(r,"MOVEMENT_DEMONSTRATION"))demos++;
                if(operation(r,"GAME_QUESTION")||operation(r,"GAME_GUESS")||operation(r,"GAME_CLUE")||operation(r,"SIGN_CLUE")){
                    if(firstUse==null)firstUse=r;revisions.add(r.at("/data/study.careGame/agreementRevision").asText());}
            }
        }
        e.put("typedTurns",typed);e.put("visualReceipts",visual);e.put("acceptedConfigurations",acceptances);e.put("usedRevisions",revisions.size());
        e.put("demonstrations",demos);e.put("studyHelp",help);e.put("operatorAssistance",assistance);e.put("guideCues",guide);
        milestone(e,"firstAgreement",firstAgreement,session);milestone(e,"firstRehearsal",firstUse,session);milestone(e,"firstUsableConfiguration",firstUsable,session);
        e.put("repairAttribution","HUMAN_CODING_REQUIRED");
    }
    private static void milestone(ObjectNode effort,String name,JsonNode record,JsonNode session){
        var value=effort.putObject(name);if(record==null){value.putNull("recordId");value.putNull("secondsFromCoordination");value.putNull("turn");return;}
        value.set("recordId",record.path("id"));value.set("at",record.path("serverRecordedAt"));value.set("turn",record.at("/data/turn"));
        try{value.put("secondsFromCoordination",Duration.between(Instant.parse(session.path("interactionStartedAt").asText()),Instant.parse(record.path("serverRecordedAt").asText())).toMillis()/1000.0);}
        catch(RuntimeException invalid){value.putNull("secondsFromCoordination");}
    }
    private static void timeline(ObjectNode result,List<JsonNode> records,JsonNode requests){
        var timeline=result.putArray("timeline");for(var r:records){String kind=r.path("kind").asText();var item=timeline.addObject();
            item.set("sequence",r.path("sequence"));item.set("recordId",r.path("id"));item.put("kind",kind);item.set("at",r.path("serverRecordedAt"));item.set("requestId",r.at("/data/requestId"));item.set("eventId",r.at("/data/eventId"));
            item.put("actor",switch(kind){case "ASSISTANCE","ARENA_REVIEW"->"OPERATOR";case "DISPLAY","MOVEMENT","CLIENT","ARENA_FEEDBACK"->"BROWSER_REPORT";
                case "ARENA_DELIVERY"->"ARENA_RENDERER";case "ARENA_STEP"->"SIMULATED_RESIDENT_AND_ROBOT";case "ARENA_ENTRY","ARENA_RANKING"->"PARTICIPANT_REQUEST";case "TURN","ACCEPTANCE"->"COMMITTED_AGENT_OPERATION";default->"STUDY_PROCEDURE";});
            for(String key:List.of("entryId","caseId","stepId","stepNumber"))if(r.path("data").has(key))item.set(key,r.path("data").path(key));
            if(kind.equals("TURN")){var operations=item.putArray("operations");for(var op:r.at("/data/journal"))operations.add(op.path("operation"));}
            if(kind.equals("CLIENT")){item.set("type",r.at("/data/type"));item.set("code",r.at("/data/code"));item.set("clientTime",r.at("/data/clientTime"));}
            if(kind.equals("PROCEDURE")){item.set("stage",r.at("/data/stage"));item.set("key",r.path("key"));}
        }
        var inputs=result.putArray("requests");for(var r:requests){var item=inputs.addObject();item.set("requestId",r.at("/receipt/requestId"));item.set("receivedAt",r.at("/receipt/receivedAt"));
            item.set("status",r.at("/receipt/status"));item.set("inputType",r.at("/receipt/inputType"));item.set("entryRoute",r.at("/receipt/entryRoute"));item.set("responseEventId",r.at("/receipt/responseEventId"));}
    }
    private static JsonNode parse(String text){try{return JSON.readTree(text);}catch(Exception invalid){return JSON.nullNode();}}
}
