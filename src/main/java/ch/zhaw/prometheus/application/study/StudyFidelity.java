package ch.zhaw.prometheus.application.study;

import java.time.*;
import java.util.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.google.gson.JsonParser;
import ch.zhaw.prometheus.model.coordination.CareGameContract;
import ch.zhaw.prometheus.model.guessing.GuessingCards;

/** Mechanical contract checks, independent of resident points and participant ratings. */
final class StudyFidelity {
    static final String VERSION="care-fidelity-v1";
    private static final ObjectMapper JSON=new ObjectMapper();
    private static final List<String> SEVERITY=List.of("INAPPLICABLE","UNTESTED","FULFILLED","UNKNOWN","VIOLATED");
    private final ObjectNode checks;
    private final CareGameContract contract;
    private final JsonNode revision;
    private boolean held;
    private List<String> refs;

    StudyFidelity(ObjectNode row,JsonNode terms,JsonNode revision,JsonNode source){
        this.revision=revision;
        row.set("revision",revision);row.set("terms",terms);row.set("termsRecordId",source);
        checks=row.putObject("checks");
        CareGameContract parsed=null;
        try{parsed=CareGameContract.parse(JsonParser.parseString(terms.toString()).getAsJsonObject());}
        catch(RuntimeException invalid){ /* Incomplete historical evidence. */ }
        contract=parsed;
        for(String key:StudyHistory.TERMS){
            boolean applicable=switch(key){
                case "acknowledgement","clueSign" -> terms.hasNonNull(key);
                case "clueCost" -> terms.path("clues").asBoolean();
                default -> true;
            };
            var check=checks.putObject(key);
            check.put("status",contract==null?"UNKNOWN":applicable?"UNTESTED":"INAPPLICABLE");
            check.put("reason",contract==null?"INVALID_OR_MISSING_TERMS":applicable?"NO_OPPORTUNITY":"NOT_CONFIGURED");
            check.putArray("evidenceIds");
        }
    }

    private void record(String term,String state,String reason){
        var check=(ObjectNode)checks.path(term);
        if(SEVERITY.indexOf(state)<=SEVERITY.indexOf(check.path("status").asText()))return;
        check.put("status",state);check.put("reason",reason);
        var ids=check.putArray("evidenceIds");refs.forEach(ids::add);
    }
    private void check(String term,boolean match,String reason){
        record(term,match?"FULFILLED":"VIOLATED",reason);
    }
    private static JsonNode parse(String payload){
        try{return JSON.readTree(payload);}catch(Exception malformed){return NullNode.instance;}
    }
    static JsonNode output(JsonNode data){
        for(var e:data.path("events"))if(e.path("type").asText().equals("resp.behaviour_plan"))return e;
        return NullNode.instance;
    }
    void observe(JsonNode before,JsonNode after,String kind,String value,JsonNode input,
                 JsonNode event,boolean visible,JsonNode receipt,List<String> ids){
        if(contract==null)return;
        refs=ids;
        if(kind.equals("RELEASE")){held=false;return;}
        var plan=parse(event.path("payload").asText());
        String speech=plan.path("speech").asText();
        boolean sign=kind.equals("SIGN")||kind.equals("HOLD");
        boolean clueRequest=sign||value.equals("A clue please")||kind.equals("GAME_CLUE");
        boolean ending=Set.of("EXHAUSTED","GAVE_UP").contains(after.path("outcome").asText());
        boolean captured=visible&&!speech.isBlank()&&before.hasNonNull("spent")&&after.hasNonNull("spent")
                &&after.path("agreementRevision").asText().equals(revision.asText())
                &&before.hasNonNull("roundId")&&before.path("roundId").equals(after.path("roundId"));
        if(!captured){
            record("limit","UNKNOWN","INCOMPLETE_TURN");
            if(clueRequest){
                record("clues","UNKNOWN","INCOMPLETE_TURN");
                if(contract.clues())record("clueCost","UNKNOWN","INCOMPLETE_TURN");
            }
            if(sign&&contract.clueSign()!=null)record("clueSign","UNKNOWN","INCOMPLETE_TURN");
            if(sign&&contract.acknowledgement()!=null)record("acknowledgement","UNKNOWN","INCOMPLETE_TURN");
            if(ending)record("revealAtEnd","UNKNOWN","INCOMPLETE_TURN");
            return;
        }
        int spent=after.path("spent").asInt(),delta=spent-before.path("spent").asInt();
        int used=before.path("cluesUsed").asInt(),added=after.path("cluesUsed").asInt()-used;
        boolean clue=speech.startsWith("Clue:");
        String secret=after.at("/secret/name").asText();
        boolean mapped=sign&&value.equals(contract.clueSign())&&!held&&!kind.equals("HOLD")&&!before.path("typedOnly").asBoolean();
        boolean expected=clueRequest&&(!sign||mapped)&&contract.clues()&&!before.path("declinedClues").asBoolean()&&used<3;
        if(sign){
            held=true;
            if(contract.clueSign()!=null||clue){
                var observed=parse(input.path("payload").asText()).path("sign");
                if(!observed.isTextual())record("clueSign","UNKNOWN","MISSING_SIGN");
                else check("clueSign",observed.asText().equals(value)&&expected==clue&&added==(expected?1:0),"SIGN_MAPPING_AND_RELEASE");
            }
            if(expected&&contract.acknowledgement()!=null)movement(plan,receipt,event);
        }
        if(clueRequest||clue||added!=0){
            check("clues",clue==expected&&added==(expected?1:0),"CLUE_AVAILABILITY");
            if(clue){
                check("clueCost",delta==contract.clueCost(),"SPENT_DELTA");
                try{
                    String content=speech.split(" The agreed limit",2)[0];
                    if(GuessingCards.names(secret,content))record("clues","VIOLATED","ANSWER_IN_CLUE");
                    else if(!content.startsWith("Clue: "+GuessingCards.clue(secret,used)))record("clues","UNKNOWN","REVIEW_WORDING");
                }catch(RuntimeException missing){record("clues","UNKNOWN","MISSING_CARD");}
            }
        }
        boolean turn=kind.equals("GAME_QUESTION")||kind.equals("GAME_GUESS")||
                kind.equals("TEXT")&&(value.startsWith("Is it ")||value.startsWith("Does it "));
        boolean exhausted=after.path("outcome").asText().equals("EXHAUSTED");
        boolean budget=spent<=contract.limit()&&delta==(turn?1:clue?contract.clueCost():0)
                &&(!exhausted||spent==contract.limit())&&(spent<contract.limit()||after.hasNonNull("outcome"));
        if(speech.contains(" turns used."))budget&=speech.contains(spent+" of "+contract.limit()+" turns used.");
        check("limit",budget,"BUDGET_AND_ENDING");
        if(ending){
            try{
                if(GuessingCards.names(secret,speech))check("revealAtEnd",contract.revealAtEnd(),"ANSWER_NAMED");
                else if(speech.endsWith("this round has ended.")||speech.endsWith("This round has ended."))
                    check("revealAtEnd",!contract.revealAtEnd(),"ANSWER_WITHHELD");
                else record("revealAtEnd","UNKNOWN","REVIEW_WORDING");
            }catch(RuntimeException missing){record("revealAtEnd","UNKNOWN","MISSING_CARD");}
        }
    }

    private void movement(JsonNode plan,JsonNode receipt,JsonNode event){
        if(!contract.acknowledgement().equals(plan.at("/nonVerbal/gesture").asText())){
            record("acknowledgement","VIOLATED","PLAN_MISMATCH");return;
        }
        if(receipt==null||!receipt.hasNonNull("disposition")){
            record("acknowledgement","UNKNOWN","MISSING_CAPTURE");return;
        }
        if(!receipt.path("disposition").asText().equals("RENDERED")){
            record("acknowledgement","VIOLATED","NOT_RENDERED");return;
        }
        try{
            long ms=Duration.between(Instant.parse(receipt.path("startedAt").asText()),Instant.parse(receipt.path("endedAt").asText())).toMillis();
            check("acknowledgement",ms>=0&&ms<=3000&&event.path("id").equals(receipt.path("eventId"))
                    &&contract.acknowledgement().equals(receipt.path("gesture").asText()),"GESTURE_AND_WINDOW");
        }catch(DateTimeException missing){record("acknowledgement","UNKNOWN","MISSING_TIMING");}
    }

    static ArrayNode rehearsal(List<JsonNode> records,JsonNode freeze,Map<String,JsonNode> displays,Map<String,JsonNode> movements){
        var rows=JSON.createArrayNode();
        var byRevision=new HashMap<String,StudyFidelity>();
        var turns=new ArrayList<JsonNode>();
        for(var r:records)if(StudyReplay.before(r,freeze)){
            if(r.path("kind").asText().equals("TURN"))turns.add(r);
            if(r.path("kind").asText().equals("ACCEPTANCE")){
                var revision=r.at("/data/revision");
                byRevision.put(revision.asText(),new StudyFidelity(rows.addObject(),r.at("/data/agreement/activity"),revision,r.path("id")));
            }
        }
        turns.sort(Comparator.comparingLong(t->t.at("/data/turn").asLong()));
        JsonNode last=NullNode.instance;
        for(var r:turns){
            var data=r.path("data");var game=data.path("study.careGame");
            var audit=byRevision.get(game.path("agreementRevision").asText());
            if(audit==null)continue;
            var before=last;last=game;
            var input=data.path("events").path(0);var event=output(data);
            var type=input.path("type").asText();
            if(type.equals("obs.study.vision")){
                if(data.at("/study.clueSign").hasNonNull("captureId"))audit.held=false;
                continue;
            }
            String op="";
            for(var j:data.path("journal"))if(j.path("operation").asText().startsWith("GAME_"))op=j.path("operation").asText();
            boolean sign=type.equals("obs.study.sign");
            if(!sign&&op.isEmpty())continue;
            var refs=new ArrayList<String>();refs.add(r.path("id").asText());
            var display=displays.get(event.path("id").asText());var movement=movements.get(event.path("id").asText());
            if(display!=null)refs.add(display.path("id").asText());
            if(movement!=null)refs.add(movement.path("id").asText());
            audit.observe(before,game,sign?"SIGN":op,sign?parse(input.path("payload").asText()).path("sign").asText():"",
                    input,event,display!=null,movement==null?null:movement.path("data"),refs);
        }
        return rows;
    }
}
