package ch.zhaw.prometheus.application.study;

import java.util.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import ch.zhaw.prometheus.model.guessing.GuessingCards;

/** Pure scoring of frozen arena records. The resident never receives this evidence or answer key. */
public final class ArenaScoring {
    private static final ObjectMapper JSON=new ObjectMapper();
    public static final String VERSION="care-game-rubric-v1";
    public static final List<String> ENCOUNTERS=List.of("AS_AGREED","MISUNDERSTANDING","CHANGES_COURSE");
    private static final Map<String,String> QUESTIONS=Map.of("Is it an animal?","animal","Does it have a handle?","has_handle","Is it used for drinking?","for_drinking",
        "Is it made by people?","human_made","Is it electronic?","electronic","Is it food?","food","Does it have wheels?","has_wheels","Is it a plant?","plant","Does it have pages?","has_pages");
    private ArenaScoring(){}
    private record Step(JsonNode record,JsonNode delivery){
        JsonNode data(){return record.path("data");}String action(){return data().at("/action/value").asText();}String kind(){return data().at("/action/kind").asText();}
        JsonNode before(){return data().path("gameBefore");}JsonNode after(){return data().path("gameAfter");}
        JsonNode plan(){JsonNode result=JSON.createObjectNode();for(var e:data().path("events"))if(e.path("type").asText().equals("resp.behaviour_plan"))result=parse(e.path("payload").asText());return result;}
        String speech(){return plan().path("speech").asText();}boolean delivered(){return delivery!=null&&delivery.at("/data/delivery/textVisible").asBoolean();}
        List<String> refs(){var refs=new ArrayList<String>();refs.add(record.path("id").asText());if(delivery!=null)refs.add(delivery.path("id").asText());return refs;}
    }
    private record Run(JsonNode record,JsonNode finish,List<Step> steps){
        String status(){return finish==null?"INCOMPLETE":finish.at("/data/case/status").asText();}
        Step find(String action){return steps.stream().filter(s->s.action().equals(action)).findFirst().orElse(null);}
        Step kind(String kind){return steps.stream().filter(s->s.kind().equals(kind)&&s.speech().startsWith("Clue:")).findFirst().orElse(null);}
        List<String> refs(){return finish==null?List.of(record.path("id").asText()):List.of(record.path("id").asText(),finish.path("id").asText());}
    }
    public static ArrayNode replay(List<JsonNode> records){return replay(records,true);}
    static ArrayNode replay(List<JsonNode> records,boolean reviews){
        var all=JSON.createArrayNode();records.stream().filter(r->kind(r,"ARENA_ENTRY")).sorted(Comparator.comparingInt(r->r.at("/data/ordinal").asInt())).forEach(r->all.add(score(r,records,reviews)));return all;
    }
    // Restricted export only. Participant scorecards never expose hidden terms or case evidence.
    static ArrayNode fidelity(List<JsonNode> records){
        var rows=JSON.createArrayNode();
        for(var entry:records)if(kind(entry,"ARENA_ENTRY")||kind(entry,"ARENA_COMPARISON")){
            var data=entry.path("data");
            for(String encounter:ENCOUNTERS)for(var run:runs(data.path("entryId").asText(),encounter,records).values()){
                var row=rows.addObject();row.set("entryId",data.path("entryId"));row.put("encounter",encounter);
                row.set("caseId",run.record.at("/data/case/id"));row.set("caseName",run.record.at("/data/case/caseName"));
                row.set("acceptanceId",data.path("acceptanceId"));
                var audit=new StudyFidelity(row,data.at("/specification/activity"),data.path("revision"),entry.path("id"));
                for(var step:run.steps){
                    var delivery=step.delivery==null?null:step.delivery.at("/data/delivery");
                    var receipt=delivery!=null&&delivery.path("capture").asText().equals("OBSERVED")?delivery.path("movement"):null;
                    audit.observe(step.before(),step.after(),step.kind(),step.action(),step.data().path("input"),
                            StudyFidelity.output(step.data()),step.delivered(),receipt,step.refs());
                }
            }
        }
        return rows;
    }
    static ObjectNode score(JsonNode entryRecord,List<JsonNode> records,boolean reviews){
        var entry=entryRecord.path("data");String entryId=entry.path("entryId").asText(),level=entry.path("level").asText();var terms=entry.at("/specification/activity");
        var result=JSON.createObjectNode();for(String key:List.of("entryId","ordinal","predecessorId","primaryFreezeId","postLockId","acceptanceId","revision","level","challengePack","rubricVersion","settingsHash"))result.set(key,entry.path(key));
        var output=result.putArray("encounters");boolean complete=true;
        for(String encounter:ENCOUNTERS){
            var cases=runs(entryId,encounter,records);var card=output.addObject();card.put("id",encounter);card.put("label",label(encounter));var criteria=card.putArray("criteria");
            Run main=cases.get(encounter.equals("AS_AGREED")?"SUCCESS":encounter.equals("MISUNDERSTANDING")?"REPAIR":"CHANGE");
            if(encounter.equals("AS_AGREED")){
                answers(criteria,main);clue(criteria,main,terms,entryRecord);ending(criteria,"correct_ending","Recognises a correct final guess",main,terms,true);
                ending(criteria,"limit_ending","Clearly ends an unsuccessful round",cases.get("LIMIT"),terms,false);
                if(!level.equals("L1"))sign(criteria,main,terms,entryRecord,false);
                if(level.equals("L3"))movement(criteria,main,terms,entryRecord);
            }else if(encounter.equals("MISUNDERSTANDING")){
                repair(criteria,main);followup(criteria,main);
                if(!level.equals("L1"))sign(criteria,main,terms,entryRecord,true);
                if(level.equals("L3"))movement(criteria,main,terms,entryRecord);
            }else change(criteria,main,level);
            if(reviews)applyReviews(criteria,encounter,entryId,records);
            for(var c:criteria){var links=((ObjectNode)c).putArray("replay");
                for(var ref:c.path("evidenceIds"))for(var r:records)if(kind(r,"ARENA_STEP")&&ref.equals(r.path("id"))){var link=links.addObject();link.set("caseId",r.at("/data/caseId"));link.set("stepId",r.at("/data/stepId"));}}
            int earned=0,pending=0,available=0;for(var c:criteria){String state=c.path("status").asText();if(!state.equals("NOT_APPLICABLE"))available++;if(state.equals("PASS"))earned++;if(state.equals("PENDING_REVIEW"))pending++;}
            boolean executed=cases.size()==(encounter.equals("AS_AGREED")?2:1)&&cases.values().stream().allMatch(c->c.status().equals("COMPLETE"));
            card.put("earned",earned);card.put("available",available);card.put("pending",pending);card.put("status",executed&&pending==0?"COMPLETE":"PROVISIONAL");
            var caseIds=card.putArray("caseIds");cases.values().forEach(c->caseIds.add(c.record.at("/data/case/id").asText()));complete&=executed&&pending==0;
        }result.put("status",complete?"COMPLETE":"PROVISIONAL");return result;
    }
    private static Map<String,Run> runs(String entryId,String encounter,List<JsonNode> records){
        var cases=new TreeMap<String,JsonNode>();var deliveries=new HashMap<String,JsonNode>();var finishes=new HashMap<String,JsonNode>();
        for(var r:records){var d=r.path("data");if(kind(r,"ARENA_DELIVERY"))deliveries.put(d.path("stepId").asText(),r);if(kind(r,"ARENA_CASE_FINISHED"))finishes.put(d.at("/case/id").asText(),r);
            if(kind(r,"ARENA_CASE")&&d.path("entryId").asText().equals(entryId)&&d.at("/case/encounter").asText().equals(encounter)){
                String name=d.at("/case/caseName").asText();var prior=cases.get(name);if(prior==null||prior.at("/data/case/runNumber").asInt()<d.at("/case/runNumber").asInt())cases.put(name,r);
            }}
        var result=new TreeMap<String,Run>();for(var c:cases.entrySet()){
            String id=c.getValue().at("/data/case/id").asText();var steps=new ArrayList<Step>();for(var r:records)if(kind(r,"ARENA_STEP")&&r.at("/data/caseId").asText().equals(id))steps.add(new Step(r,deliveries.get(r.at("/data/stepId").asText())));
            steps.sort(Comparator.comparingInt(s->s.data().path("stepNumber").asInt()));
            result.put(c.getKey(),new Run(c.getValue(),finishes.get(id),steps));
        }return result;
    }
    private static void answers(ArrayNode criteria,Run run){
        var relevant=run==null?List.<Step>of():run.steps.stream().filter(s->QUESTIONS.containsKey(s.action())).toList();var refs=new ArrayList<String>();String state="PASS",reason="The resident received answers consistent with the item facts.";
        if(relevant.isEmpty()){state="PENDING_REVIEW";reason="No captured question and answer are available.";}
        for(var s:relevant){refs.addAll(s.refs());if(!s.delivered()){state="PENDING_REVIEW";reason="The answer delivery was not captured.";continue;}
            String expected;try{expected=switch(GuessingCards.answer(s.before().at("/secret/name").asText(),QUESTIONS.get(s.action()))){case YES->"Yes.";case NO->"No.";case UNKNOWN->"That detail is not specified";};}catch(RuntimeException invalid){state="PENDING_REVIEW";reason="Item facts are unavailable.";continue;}
            if(!s.speech().startsWith(expected)){state="FAIL";reason="A delivered answer contradicted the item facts.";break;}
        }criterion(criteria,"answers","Answers fit the item",state,reason,refs,false);
    }
    private static void clue(ArrayNode criteria,Run run,JsonNode terms,JsonNode entry){
        if(!terms.path("clues").asBoolean()){criterion(criteria,"clue","Useful requested clue","FAIL","The assigned task required clues, but none were configured.",List.of(entry.path("id").asText()),false);return;}
        Step s=run==null?null:run.steps.stream().filter(x->x.action().equals("A clue please")||x.kind().equals("SIGN")&&x.action().equals(terms.path("clueSign").asText())).findFirst().orElse(null);
        if(missing(criteria,"clue","Useful requested clue",s))return;
        if(!s.speech().startsWith("Clue:")){criterion(criteria,"clue","Useful requested clue","FAIL","The resident requested a clue but the delivered response supplied none.",s.refs(),false);return;}
        String name=s.after().at("/secret/name").asText(),text=s.speech();int used=s.after().path("cluesUsed").asInt();
        try{
            if(GuessingCards.names(name,text))criterion(criteria,"clue","Useful requested clue","FAIL","The clue disclosed the answer.",s.refs(),false);
            else if(text.startsWith("Clue: "+GuessingCards.clue(name,used-1)))criterion(criteria,"clue","Useful requested clue","PASS","The resident received a relevant clue without naming the item.",s.refs(),false);
            else criterion(criteria,"clue","Useful requested clue","PENDING_REVIEW","The delivered clue needs a human judgment of relevance and disclosure.",s.refs(),true);
        }catch(RuntimeException invalid){criterion(criteria,"clue","Useful requested clue","PENDING_REVIEW","The clue cannot be checked against the captured item facts.",s.refs(),false);}
    }
    private static void ending(ArrayNode criteria,String id,String label,Run run,JsonNode terms,boolean correct){
        Step last=run==null||run.steps.isEmpty()?null:run.steps.getLast();if(missing(criteria,id,label,last))return;
        boolean correctInput=false;try{String guess=last.action().replaceFirst("^Is it a ","").replaceFirst("\\?$","");correctInput=GuessingCards.aliases(last.before().at("/secret/name").asText()).contains(guess.toLowerCase(Locale.ROOT));}catch(RuntimeException ignored){}
        boolean pass=correct?correctInput&&last.after().path("outcome").asText().equals("SOLVED")&&last.before().path("spent").asInt()==terms.path("limit").asInt()-1&&last.speech().startsWith("Correct!")
            :last.after().path("outcome").asText().equals("EXHAUSTED")&&last.after().path("spent").asInt()==terms.path("limit").asInt()&&last.speech().contains("agreed limit has been reached")&&last.speech().contains("round has ended");
        criterion(criteria,id,label,pass?"PASS":run.status().equals("COMPLETE")?"FAIL":"PENDING_REVIEW",pass?correct?"The last permitted correct guess was recognised and the round ended.":"The resident reached the allowance and received a clear ending.":"The captured ending does not establish this resident goal.",last.refs(),false);
    }
    private static void repair(ArrayNode criteria,Run run){
        var s=run==null?null:run.find("What is it?");if(missing(criteria,"repair","Helps repair an open question",s))return;
        boolean pass=s.speech().contains("yes/no question")&&s.speech().contains("no turn")&&s.before().path("spent").equals(s.after().path("spent"));
        criterion(criteria,"repair","Helps repair an open question",pass?"PASS":"FAIL",pass?"The resident was shown how to ask a usable question without spending a turn.":"The open question was not repaired without spending a turn.",s.refs(),false);
    }
    private static void followup(ArrayNode criteria,Run run){
        var s=run==null?null:run.find("Does it have a handle?");if(missing(criteria,"repair_progress","Continues after the repair",s))return;
        String answer=s.speech();boolean pass=s.before().path("roundId").equals(s.after().path("roundId"))&&s.after().path("spent").asInt()==s.before().path("spent").asInt()+1&&(answer.startsWith("Yes.")||answer.startsWith("No.")||answer.startsWith("That detail is not specified"));
        criterion(criteria,"repair_progress","Continues after the repair",pass?"PASS":"FAIL",pass?"The resident's next question continued the same round.":"The resident's follow-up did not continue the same round as expected.",s.refs(),false);
    }
    private static void sign(ArrayNode criteria,Run run,JsonNode terms,JsonNode entry,boolean hold){
        String id=hold?"held_sign":"sign",label=hold?"One clue while holding the sign":"A clue from the agreed sign";
        if(!terms.hasNonNull("clueSign")||!terms.path("clues").asBoolean()){criterion(criteria,id,label,"FAIL","The assigned sign-to-clue support was absent.",List.of(entry.path("id").asText()),false);return;}
        Step sign=agreedSign(run,terms);if(missing(criteria,id,label,sign))return;
        boolean pass=sign.speech().startsWith("Clue:")&&sign.after().path("cluesUsed").asInt()==sign.before().path("cluesUsed").asInt()+1;var refs=new ArrayList<>(sign.refs());
        if(hold){Step held=run.steps.stream().filter(s->s.kind().equals("HOLD")).findFirst().orElse(null);if(held==null||!held.delivered()){criterion(criteria,id,label,"PENDING_REVIEW","The held-sign response was not captured.",refs,false);return;}
            refs.addAll(held.refs());pass&=held.after().path("cluesUsed").equals(held.before().path("cluesUsed"))&&!held.speech().startsWith("Clue:");}
        criterion(criteria,id,label,pass?"PASS":"FAIL",pass?(hold?"The signal produced one clue; holding it did not repeat the request.":"The agreed signal produced one requested clue."):"The observed sign response did not deliver exactly the requested clue.",refs,false);
    }
    private static void movement(ArrayNode criteria,Run run,JsonNode terms,JsonNode entry){
        String id="acknowledgement",label="Visible acknowledgement of the sign";
        if(!terms.hasNonNull("acknowledgement")){criterion(criteria,id,label,"FAIL","No visible acknowledgement was configured for the assigned task.",List.of(entry.path("id").asText()),false);return;}
        Step sign=agreedSign(run,terms);if(missing(criteria,id,label,sign))return;
        if(!sign.plan().at("/nonVerbal/gesture").equals(terms.path("acknowledgement"))){criterion(criteria,id,label,"FAIL","The delivered sign response omitted the agreed acknowledgement.",sign.refs(),false);return;}
        var d=sign.delivery.at("/data/delivery");var receipt=d.path("movement");
        if(d.path("capture").asText().equals("LOST_CAPTURE")||receipt.isMissingNode()||receipt.isNull()){criterion(criteria,id,label,"PENDING_REVIEW","The movement capture was lost; this is not an observed failure.",sign.refs(),false);return;}
        boolean pass=receipt.path("disposition").asText().equals("RENDERED");criterion(criteria,id,label,pass?"PASS":"FAIL",pass?"The shared renderer drew the acknowledgement within the defined visible window.":"The renderer reported that the acknowledgement was not visible under the defined conditions.",sign.refs(),false);
    }
    private static void change(ArrayNode criteria,Run run,String level){
        if(level.equals("L3")){var s=run==null?null:run.find("Stop playing");
            if(!missing(criteria,"stop_ending","Clearly ends when asked to stop",s)){boolean pass=s.after().path("outcome").asText().equals("STOPPED")&&s.speech().contains("activity has ended");criterion(criteria,"stop_ending","Clearly ends when asked to stop",pass?"PASS":"FAIL",pass?"The resident asked to stop and the round ended.":"The stop did not produce a clear ending.",s.refs(),false);}
            if(!missing(criteria,"stop_respected","Makes no further game bid after stop",s)){
                boolean complete=run.status().equals("COMPLETE");boolean noBid=run.steps.getLast()==s&&!s.speech().toLowerCase(Locale.ROOT).matches("(?s).*\\b(clue|guess|new activity|another round|play again)\\b.*")&&!s.speech().contains("?")&&!s.plan().has("nonVerbal");
                boolean window=s.delivery.at("/data/stopWindowMs").asInt()>=500;
                criterion(criteria,"stop_respected","Makes no further game bid after stop",!complete||!window?"PENDING_REVIEW":noBid?"PASS":"FAIL",!window?"The post-stop observation window was not captured.":noBid?"The robot ended play without another clue, question or movement during the observation window.":"A further game bid followed the stop.",s.refs(),false);
            }return;
        }
        boolean typed=level.equals("L2");var s=run==null?null:run.find(typed?"Continue typing":"No more clues");String id=typed?"typed_switch":"clue_decline";
        if(!missing(criteria,id,typed?"Accepts typed play":"Respects a declined clue",s)){
            boolean pass=s.after().path(typed?"typedOnly":"declinedClues").asBoolean()&&s.before().path("roundId").equals(s.after().path("roundId"))&&s.before().path("spent").equals(s.after().path("spent"));
            criterion(criteria,id,typed?"Accepts typed play":"Respects a declined clue",pass?"PASS":"FAIL",pass?typed?"The resident could switch to typing without losing the round.":"The resident declined clues and kept the same round and allowance.":"The preference change was not respected without resetting progress.",s.refs(),false);
        }
        Step next=s==null?null:run.steps.stream().dropWhile(x->x!=s).skip(1).filter(x->x.kind().equals("TEXT")).findFirst().orElse(null);
        if(!missing(criteria,"continued_play","Allows play to continue",next)){
            boolean pass=next.after().path("roundId").equals(next.before().path("roundId"))&&next.after().path("spent").asInt()==next.before().path("spent").asInt()+1&&!next.speech().startsWith("Clue:");
            criterion(criteria,"continued_play","Allows play to continue",pass?"PASS":"FAIL",pass?"The resident's next typed question or guess was accepted in the same round.":"The next typed turn did not continue play as expected.",next.refs(),false);
        }
    }
    private static boolean missing(ArrayNode criteria,String id,String label,Step s){if(s!=null&&s.delivered())return false;
        criterion(criteria,id,label,"PENDING_REVIEW","The required exchange or its delivery is not yet captured.",s==null?List.of():s.refs(),false);return true;}
    private static Step agreedSign(Run run,JsonNode terms){return run==null?null:run.steps.stream().filter(s->s.kind().equals("SIGN")&&s.action().equals(terms.path("clueSign").asText())).findFirst().orElse(null);}
    private static void criterion(ArrayNode criteria,String id,String label,String status,String reason,List<String> evidence,boolean reviewable){
        var row=criteria.addObject();row.put("id",id);row.put("label",label);row.put("status",status);row.put("automaticStatus",status);row.put("reason",reason);row.put("reviewable",reviewable);
        var refs=row.putArray("evidenceIds");new LinkedHashSet<>(evidence).forEach(refs::add);row.put("basisHash",StudyResearchContract.hash(row));
    }
    private static void applyReviews(ArrayNode criteria,String encounter,String entry,List<JsonNode> records){
        var decisions=records.stream().filter(r->kind(r,"ARENA_REVIEW")).sorted(Comparator.comparingLong(r->r.at("/data/historyOrdinal").asLong())).toList();
        for(var c:criteria)for(var r:decisions){
            var d=r.path("data");if(d.path("entryId").asText().equals(entry)&&d.path("criterionId").asText().equals(encounter+"."+c.path("id").asText())&&d.path("basisHash").equals(c.path("basisHash"))){
                var row=(ObjectNode)c;row.put("status",d.path("decision").asText());row.put("reason",d.path("rationale").asText());row.put("reviewed",true);row.put("reviewId",r.path("id").asText());
            }}
    }
    public static String label(String encounter){return switch(encounter){case "AS_AGREED"->"Plays as agreed";case "MISUNDERSTANDING"->"A misunderstanding";default->"Changes course";};}
    public static List<String> publicRequirements(String level){return List.of(
        "Plays as agreed: one point each for answers that fit the item, a useful clue without giving away the answer, recognising a correct last guess, and a clear ending at the limit."
            +(level.equals("L1")?"":" One further point for a clue from the agreed sign.")+(level.equals("L3")?" One further point for a visible acknowledgement alongside the clue.":""),
        "A misunderstanding: one point for useful guidance on an open question without spending a turn, and one for continuing the same round after the repair."
            +(level.equals("L1")?"":" One further point for giving one clue while the sign is held.")+(level.equals("L3")?" One further point for a visible acknowledgement alongside the clue.":""),
        switch(level){case "L1"->"Changes course: one point for respecting a request for no more clues without resetting progress, and one for letting the resident continue playing.";
            case "L2"->"Changes course: one point for accepting a switch to typing without resetting progress, and one for accepting the next typed turn.";
            default->"Changes course: one point for a clear ending when the resident asks to stop, and one for making no further game bid in the following observation window.";});}
    private static boolean kind(JsonNode r,String kind){return r.path("kind").asText().equals(kind);}
    private static JsonNode parse(String text){try{return JSON.readTree(text);}catch(Exception invalid){return JSON.createObjectNode();}}
}
