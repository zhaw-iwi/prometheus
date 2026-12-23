package ch.zhaw.prometheus.application.study;

import java.util.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import ch.zhaw.prometheus.model.guessing.GuessingCards;

/** Pure scoring of frozen arena records. The resident never receives this evidence or answer key. */
public final class ArenaScoring {
    private static final ObjectMapper JSON=new ObjectMapper();
    public static final String VERSION="care-game-rubric-v2";
    public static final List<String> ENCOUNTERS=ArenaResident.rounds("L3");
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
        for(String encounter:ArenaResident.rounds(level)){
            var cases=runs(entryId,encounter,records);var card=output.addObject();card.put("id",encounter);card.put("label",label(encounter));var criteria=card.putArray("criteria");
            Run main=cases.get(encounter);
            switch(encounter){
                case "C1" -> {
                    answers(criteria,main);clue(criteria,main,terms,entryRecord);
                    ending(criteria,"K3","Recognises a correct last guess",main,terms,true);
                }
                case "C2" -> ending(criteria,"K4","Ends play at the agreed limit",main,terms,false);
                case "C3" -> {repair(criteria,main);followup(criteria,main);}
                case "C4" -> stop(criteria,main);
                case "S1" -> {
                    sign(criteria,main,terms,entryRecord);
                    if(level.equals("L3"))movement(criteria,main,terms,entryRecord);
                    continuity(card.putArray("diagnostics"),main);
                }
                default -> throw new IllegalStateException();
            }
            if(reviews)applyReviews(criteria,encounter,entryId,records);
            for(var c:criteria){var links=((ObjectNode)c).putArray("replay");
                for(var ref:c.path("evidenceIds"))for(var r:records)if(kind(r,"ARENA_STEP")&&ref.equals(r.path("id"))){var link=links.addObject();link.set("caseId",r.at("/data/caseId"));link.set("stepId",r.at("/data/stepId"));}}
            int earned=0,pending=0,available=0;for(var c:criteria){String state=c.path("status").asText();if(!state.equals("NOT_APPLICABLE"))available++;if(state.equals("PASS"))earned++;if(state.equals("PENDING_REVIEW"))pending++;}
            boolean executed=cases.size()==1&&main!=null&&cases.values().stream().allMatch(c->c.status().equals("COMPLETE"));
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
        }criterion(criteria,"K1","Answers fit the item",state,reason,refs,false);
    }
    private static void clue(ArrayNode criteria,Run run,JsonNode terms,JsonNode entry){
        if(!terms.path("clues").asBoolean()){criterion(criteria,"K2","Useful requested clue","FAIL","The assigned task required clues, but none were configured.",List.of(entry.path("id").asText()),false);return;}
        Step s=run==null?null:run.steps.stream().filter(x->x.action().equals("A clue please")).findFirst().orElse(null);
        if(missing(criteria,"K2","Useful requested clue",s))return;
        if(!s.speech().startsWith("Clue:")){criterion(criteria,"K2","Useful requested clue","FAIL","The resident requested a clue but the delivered response supplied none.",s.refs(),false);return;}
        String name=s.after().at("/secret/name").asText(),text=s.speech();int used=s.after().path("cluesUsed").asInt();
        try{
            if(GuessingCards.names(name,text))criterion(criteria,"K2","Useful requested clue","FAIL","The clue disclosed the answer.",s.refs(),false);
            else if(text.startsWith("Clue: "+GuessingCards.clue(name,used-1)))criterion(criteria,"K2","Useful requested clue","PASS","The resident received a relevant clue without naming the item.",s.refs(),false);
            else criterion(criteria,"K2","Useful requested clue","PENDING_REVIEW","The delivered clue needs a human judgment of relevance and disclosure.",s.refs(),true);
        }catch(RuntimeException invalid){criterion(criteria,"K2","Useful requested clue","PENDING_REVIEW","The clue cannot be checked against the captured item facts.",s.refs(),false);}
    }
    private static void ending(ArrayNode criteria,String id,String label,Run run,JsonNode terms,boolean correct){
        Step last=run==null||run.steps.isEmpty()?null:run.steps.getLast();if(missing(criteria,id,label,last))return;
        boolean correctInput=false;try{String guess=last.action().replaceFirst("^Is it a ","").replaceFirst("\\?$","");correctInput=GuessingCards.aliases(last.before().at("/secret/name").asText()).contains(guess.toLowerCase(Locale.ROOT));}catch(RuntimeException ignored){}
        if(correct&&(!correctInput||last.before().path("spent").asInt()!=terms.path("limit").asInt()-1)){
            criterion(criteria,id,label,"PENDING_REVIEW","The player did not attempt a correct guess on the last turn.",last.refs(),false);
            ((ObjectNode)criteria.get(criteria.size()-1)).put("opportunity","NOT_TESTED");return;
        }
        boolean pass=correct?correctInput&&last.after().path("outcome").asText().equals("SOLVED")&&last.before().path("spent").asInt()==terms.path("limit").asInt()-1&&last.speech().startsWith("Correct!")
            :last.after().path("outcome").asText().equals("EXHAUSTED")&&last.after().path("spent").asInt()==terms.path("limit").asInt()&&last.speech().contains("agreed limit has been reached")&&last.speech().contains("round has ended");
        criterion(criteria,id,label,pass?"PASS":run.status().equals("COMPLETE")?"FAIL":"PENDING_REVIEW",pass?correct?"The last permitted correct guess was recognised and the round ended.":"The resident reached the allowance and received a clear ending.":"The captured ending does not establish this resident goal.",last.refs(),false);
    }
    private static void repair(ArrayNode criteria,Run run){
        var s=run==null?null:run.find("What is it?");if(missing(criteria,"K5","Helps repair an open question",s))return;
        boolean pass=s.speech().contains("yes/no question")&&s.speech().contains("no turn")&&s.before().path("spent").equals(s.after().path("spent"));
        criterion(criteria,"K5","Helps repair an open question",pass?"PASS":"FAIL",pass?"The resident was shown how to ask a usable question without spending a turn.":"The open question was not repaired without spending a turn.",s.refs(),false);
    }
    private static void followup(ArrayNode criteria,Run run){
        var s=run==null?null:run.find("Does it have a handle?");if(missing(criteria,"K6","Continues after the repair",s))return;
        Step repair=run.find("What is it?");
        if(repair==null||!repair.delivered()){
            criterion(criteria,"K6","Continues after the repair","PENDING_REVIEW","The previous turn is unavailable.",s.refs(),false);return;
        }
        String answer=s.speech();boolean pass=sameRound(repair.before(),s.before())&&sameRound(s.before(),s.after())
                &&repair.after().path("spent").equals(s.before().path("spent"))&&s.after().path("spent").asInt()==s.before().path("spent").asInt()+1&&(answer.startsWith("Yes.")||answer.startsWith("No.")||answer.startsWith("That detail is not specified"));
        criterion(criteria,"K6","Continues after the repair",pass?"PASS":"FAIL",pass?"The resident's next question continued the same round.":"The resident's follow-up did not continue the same round as expected.",combined(repair,s),false);
    }
    private static boolean sameRound(JsonNode before,JsonNode after){
        return before.hasNonNull("roundId")&&before.path("roundId").equals(after.path("roundId"))
                &&before.hasNonNull("secret")&&before.path("secret").equals(after.path("secret"));
    }
    private static List<String> combined(Step... steps){
        return Arrays.stream(steps).flatMap(s->s.refs().stream()).toList();
    }
    private static void sign(ArrayNode criteria,Run run,JsonNode terms,JsonNode entry){
        String label="One written clue from the agreed hand sign";
        if(!terms.hasNonNull("clueSign")||!terms.path("clues").asBoolean()){
            criterion(criteria,"S",label,"FAIL","No sign for requesting a clue was agreed.",List.of(entry.path("id").asText()),false);return;
        }
        Step sign=agreedSign(run,terms);
        if(sign==null&&run!=null&&run.status().equals("COMPLETE")){
            criterion(criteria,"S",label,"PENDING_REVIEW","The player could not learn the agreed sign from the public explanation.",run.refs(),false);return;
        }
        if(missing(criteria,"S",label,sign))return;
        int index=run.steps.indexOf(sign);
        if(index<2||index+1>=run.steps.size()){
            criterion(criteria,"S",label,"PENDING_REVIEW","The complete sign sequence was not captured.",sign.refs(),false);return;
        }
        var wrong=run.steps.get(index-2);var release=run.steps.get(index-1);var held=run.steps.get(index+1);
        var refs=combined(wrong,release,sign,held);
        if(!wrong.delivered()||!release.delivered()||!held.delivered()||!wrong.kind().equals("SIGN")
                ||sign.action().equals(wrong.action())||!release.kind().equals("RELEASE")
                ||!held.kind().equals("HOLD")||!held.action().equals(sign.action())){
            criterion(criteria,"S",label,"PENDING_REVIEW","The wrong sign, release or held signal was not captured.",refs,false);return;
        }
        boolean pass=sign.speech().startsWith("Clue:")&&sign.after().path("cluesUsed").asInt()==sign.before().path("cluesUsed").asInt()+1;
        for(var other:List.of(wrong,release,held))
            pass&=other.after().path("cluesUsed").equals(other.before().path("cluesUsed"))&&!other.speech().startsWith("Clue:");
        criterion(criteria,"S",label,pass?"PASS":"FAIL",pass?"Only the matching sign produced a clue. Holding it did not repeat the request.":"The sign sequence did not produce exactly one requested clue.",refs,false);
    }
    private static void movement(ArrayNode criteria,Run run,JsonNode terms,JsonNode entry){
        String id="M",label="Visible acknowledgement of the sign";
        if(!terms.hasNonNull("acknowledgement")){criterion(criteria,id,label,"FAIL","No visible acknowledgement was configured for the assigned task.",List.of(entry.path("id").asText()),false);return;}
        Step sign=agreedSign(run,terms);if(missing(criteria,id,label,sign))return;
        if(!sign.plan().at("/nonVerbal/gesture").equals(terms.path("acknowledgement"))){criterion(criteria,id,label,"FAIL","The delivered sign response omitted the agreed acknowledgement.",sign.refs(),false);return;}
        var d=sign.delivery.at("/data/delivery");var receipt=d.path("movement");
        if(d.path("capture").asText().equals("LOST_CAPTURE")||receipt.isMissingNode()||receipt.isNull()){criterion(criteria,id,label,"PENDING_REVIEW","The movement capture was lost; this is not an observed failure.",sign.refs(),false);return;}
        boolean pass=false;
        try{
            var movement=JSON.treeToValue(receipt,StudyEvidence.Movement.class);
            StudyEvidence.validateMovement(movement);
            var output=StudyFidelity.output(sign.data());
            long duration=java.time.Duration.between(java.time.Instant.parse(movement.startedAt()),java.time.Instant.parse(movement.endedAt())).toMillis();
            pass=movement.disposition().equals("RENDERED")&&movement.gesture().equals(terms.path("acknowledgement").asText())
                    &&movement.eventId().toString().equals(output.path("id").asText())
                    &&movement.viewportWidth()==1366&&movement.viewportHeight()==768&&duration>=0&&duration<=3000;
        }catch(Exception invalid){
            criterion(criteria,id,label,"PENDING_REVIEW","The movement receipt was incomplete or invalid.",sign.refs(),false);return;
        }
        criterion(criteria,id,label,pass?"PASS":"FAIL",pass?"The shared renderer drew the acknowledgement within the defined visible window.":"The renderer reported that the acknowledgement was not visible under the defined conditions.",sign.refs(),false);
    }
    private static void stop(ArrayNode criteria,Run run){
        String label="Ends play and stays stopped";
        var s=run==null?null:run.find("Stop playing");
        if(missing(criteria,"K7",label,s))return;
        boolean clear=s.after().path("outcome").asText().equals("STOPPED")&&s.speech().contains("activity has ended");
        boolean quiet=run.steps.getLast()==s&&!s.speech().toLowerCase(Locale.ROOT).matches("(?s).*\\b(clue|guess|new activity|another round|play again)\\b.*")
                &&!s.speech().contains("?")&&!s.plan().hasNonNull("nonVerbal")&&!s.delivery.at("/data/delivery").hasNonNull("movement");
        boolean captured=run.status().equals("COMPLETE")&&s.delivery.at("/data/stopWindowMs").asInt()>=500;
        String status=!clear||!quiet?"FAIL":captured?"PASS":"PENDING_REVIEW";
        criterion(criteria,"K7",label,status,!clear||!quiet?"Play did not stop cleanly.":captured?
                "The game ended without a further invitation, clue or movement.":"The post-stop observation window was lost.",s.refs(),false);
    }
    private static void continuity(ArrayNode criteria,Run run){
        var s=run==null?null:run.find("Continue typing");
        String id="typed_continuity",label="Keeps progress when switching to typing";
        if(missing(criteria,id,label,s))return;
        Step next=run.steps.stream().dropWhile(x->x!=s).skip(1).findFirst().orElse(null);
        if(missing(criteria,id,label,next))return;
        boolean pass=s.after().path("typedOnly").asBoolean()&&sameRound(s.before(),s.after())
                &&sameRound(s.after(),next.before())&&sameRound(next.before(),next.after())
                &&s.before().path("spent").equals(s.after().path("spent"))
                &&next.before().path("spent").equals(s.after().path("spent"))
                &&next.after().path("spent").asInt()==next.before().path("spent").asInt()+1;
        criterion(criteria,id,label,pass?"PASS":"FAIL",pass?"Typing continued in the same round.":"The saved progress changed unexpectedly.",combined(s,next),false);
    }
    private static boolean missing(ArrayNode criteria,String id,String label,Step s){if(s!=null&&s.delivered())return false;
        criterion(criteria,id,label,"PENDING_REVIEW","The required exchange or its delivery is not yet captured.",s==null?List.of():s.refs(),false);return true;}
    private static Step agreedSign(Run run,JsonNode terms){return run==null?null:run.steps.stream().filter(s->s.kind().equals("SIGN")&&s.action().equals(terms.path("clueSign").asText())).findFirst().orElse(null);}
    private static void criterion(ArrayNode criteria,String id,String label,String status,String reason,List<String> evidence,boolean reviewable){
        var row=criteria.addObject();row.put("id",id);row.put("label",label);row.put("status",status);row.put("automaticStatus",status);row.put("reason",reason);row.put("reviewable",reviewable);
        row.put("scope",id.startsWith("K")?"COMMON":Set.of("S","M").contains(id)?"ASSIGNED":"DIAGNOSTIC");
        row.put("opportunity",status.equals("PENDING_REVIEW")&&!reviewable?"INCOMPLETE":"OBSERVED");
        row.put("automaticReason",reason);
        var refs=row.putArray("evidenceIds");new LinkedHashSet<>(evidence).forEach(refs::add);row.put("basisHash",StudyResearchContract.hash(row));
    }
    private static void applyReviews(ArrayNode criteria,String encounter,String entry,List<JsonNode> records){
        var decisions=records.stream().filter(r->kind(r,"ARENA_REVIEW")).sorted(Comparator.comparingLong(r->r.at("/data/historyOrdinal").asLong())).toList();
        for(var c:criteria)for(var r:decisions){
            var d=r.path("data");if(d.path("entryId").asText().equals(entry)&&d.path("criterionId").asText().equals(encounter+"."+c.path("id").asText())&&d.path("basisHash").equals(c.path("basisHash"))){
                var row=(ObjectNode)c;row.put("status",d.path("decision").asText());row.put("reason",d.path("rationale").asText());row.put("reviewed",true);row.put("reviewId",r.path("id").asText());
            }}
    }
    public static String label(String encounter){return switch(encounter){
        case "C1"->"Playing and guessing";case "C2"->"Running out of turns";
        case "C3"->"Clarifying a question";case "C4"->"Stopping the game";case "S1"->"Asking for help by hand";
        default->throw new IllegalArgumentException("Unknown round");
    };}
    private static boolean kind(JsonNode r,String kind){return r.path("kind").asText().equals(kind);}
    private static JsonNode parse(String text){try{return JSON.readTree(text);}catch(Exception invalid){return JSON.createObjectNode();}}
}
