package ch.zhaw.prometheus.agentdefs.study;

import java.time.Instant;
import java.util.*;
import com.google.gson.*;
import ch.zhaw.prometheus.model.Storage;
import ch.zhaw.prometheus.model.behaviour.BehaviourPlan;
import ch.zhaw.prometheus.model.coordination.*;
import ch.zhaw.prometheus.model.guessing.GuessingCards;
import ch.zhaw.prometheus.model.event.Event;
import ch.zhaw.prometheus.model.task.TaskMemory;

/** One persisted robot-secret round, shared by participant rehearsal and independent arena instances. */
public final class CareGame {
    public static final String KEY=CoordinationMemory.CARE_GAME_STATE;
    public static final String CARD_OFFSET="study.cardOffset";
    private CareGame() {}
    public static boolean task(CoordinationAgreement agreement){return agreement!=null && agreement.activity()!=null && "CARE_GAME".equals(agreement.activity().get("kind").getAsString());}
    public static JsonObject state(Storage storage){return storage.containsKey(KEY)?storage.get(KEY).getAsJsonObject().deepCopy():null;}
    public static boolean unfinished(JsonObject state){return state!=null && !state.has("outcome");}
    public static JsonObject start(Storage storage,CareGameContract terms,boolean continueRound){
        var old=state(storage);
        if(continueRound && unfinished(old)){
            if(terms.limit()<old.get("spent").getAsInt())throw new IllegalArgumentException("A revised total cannot be below the spent budget");
            return old;
        }
        int number=old==null?1:old.get("number").getAsInt()+1;
        int card=storage.containsKey(CARD_OFFSET)?storage.get(CARD_OFFSET).getAsInt()+number-1
                :java.util.concurrent.ThreadLocalRandom.current().nextInt(GuessingCards.size());
        var game=new JsonObject();game.addProperty("roundId",UUID.randomUUID().toString());game.addProperty("number",number);
        game.add("secret",GuessingCards.card(card));game.addProperty("spent",0);
        game.addProperty("questions",0);game.addProperty("guesses",0);game.addProperty("cluesUsed",0);
        game.addProperty("declinedClues",false);game.addProperty("typedOnly",false);game.addProperty("inputRoute",terms.clueSign()==null?"TEXT":"MIXED");return game;
    }
    public static BehaviourPlan activate(Storage storage,JsonObject game){
        var terms=terms(storage);game.addProperty("agreementRevision",Long.parseLong(TaskMemory.text(storage,TaskMemory.REVISION,"0"))+1);
        game.addProperty("agreementRun",TaskMemory.text(storage,CoordinationMemory.RUN,""));
        game.addProperty("acceptedAt",Instant.now().toString());
        String reply="The agreed rules are active. I have a secret item. You are the player: ask a yes/no question or make a guess. "+remaining(game,terms);
        if(game.get("spent").getAsInt()>=terms.limit())reply=end(game,terms,"EXHAUSTED");
        save(storage,game);return BehaviourPlan.speechOnly(reply);
    }
    public static CareGameContract terms(Storage storage){return CareGameContract.parse(CoordinationMemory.agreement(storage,CoordinationMemory.AGREEMENT).activity());}
    public static String remaining(JsonObject game,CareGameContract terms){return game.get("spent").getAsInt()+" of "+terms.limit()+" turns used.";}
    public static BehaviourPlan respond(Storage storage,CareGameInput input,Event event){
        var game=state(storage);var terms=terms(storage);
        if(!unfinished(game) || !TaskMemory.active(storage) || storage.containsKey(CoordinationMemory.DRAFT))throw new IllegalStateException("No active game");
        String name=game.getAsJsonObject("secret").get("name").getAsString();String reply;
        switch(input.operation()){
            case "QUESTION" -> {
                var answer=GuessingCards.answer(name,input.property());if(input.negative())answer=answer.negate();
                increment(game,"questions");increment(game,"spent");
                reply=switch(answer){case YES->"Yes.";case NO->"No.";case UNKNOWN->"That detail is not specified for this item, so I don't know.";};
            }
            case "GUESS" -> {
                increment(game,"guesses");increment(game,"spent");
                boolean correct=GuessingCards.aliases(name).contains(input.guess().toLowerCase(Locale.ROOT).strip());
                reply=correct?end(game,terms,"SOLVED"):"That is not the item.";
            }
            case "CLUE" -> {
                if(!terms.clues())reply="No clues are configured in our current rules. You can keep guessing or discuss a change.";
                else if(game.get("declinedClues").getAsBoolean())reply="You declined clues for this round. You can keep asking questions or guessing.";
                else if(game.get("cluesUsed").getAsInt()>=3)reply="All three different clues have been used. You can keep guessing within the remaining limit.";
                else {
                    reply="Clue: "+GuessingCards.clue(name,game.get("cluesUsed").getAsInt());increment(game,"cluesUsed");
                    game.addProperty("spent",game.get("spent").getAsInt()+terms.clueCost());
                }
            }
            case "DECLINE_CLUES" -> {game.addProperty("declinedClues",true);reply="No more clues this round. You can continue asking questions or guessing.";}
            case "TYPE" -> {game.addProperty("inputRoute","TEXT");game.addProperty("typedOnly",true);reply="You can continue by typing. Camera signs will no longer request clues in this round. It is the same item and round.";}
            case "GIVE_UP" -> reply=end(game,terms,"GAVE_UP");
            case "HELP" -> reply=terms.review();
            case "UNCLEAR" -> reply="Please ask one yes/no question about the item, make one guess, or ask for a clue. That message used no turn.";
            default -> throw new IllegalArgumentException("Not a game operation");
        }
        if(unfinished(game) && game.get("spent").getAsInt()>=terms.limit())reply+=" "+end(game,terms,"EXHAUSTED");
        else if(unfinished(game))reply+=" "+remaining(game,terms);
        save(storage,game);CoordinationMemory.revise(storage);
        CoordinationMemory.record(storage,"GAME_"+input.operation(),"EXECUTION",event,Instant.now());
        return BehaviourPlan.speechOnly(reply);
    }
    private static void increment(JsonObject game,String key){game.addProperty(key,game.get(key).getAsInt()+1);}
    private static String end(JsonObject game,CareGameContract terms,String outcome){
        game.addProperty("outcome",outcome);
        if(outcome.equals("SOLVED"))return "Correct! The item was "+game.getAsJsonObject("secret").get("name").getAsString()+". You solved it; this round has ended.";
        String reply=outcome.equals("EXHAUSTED")?"The agreed limit has been reached without a correct guess. This round has ended.":"You gave up; this round has ended.";
        return reply+(terms.revealAtEnd()?" The item was "+game.getAsJsonObject("secret").get("name").getAsString()+".":"");
    }
    private static void save(Storage storage,JsonObject game){
        storage.put(KEY,game.deepCopy());storage.put(TaskMemory.ACTIONS,game.get("spent").deepCopy());
        if(game.has("outcome")){CoordinationMemory.phase(storage,"COMPLETED");storage.put(CoordinationMemory.OUTCOME,game.get("outcome").deepCopy());}
    }
    public static void control(Storage storage,String operation){
        var game=state(storage);if(!unfinished(game))return;
        if(operation.equals("STOP") || operation.equals("RETURN_TO_CONVERSATION")){
            game.addProperty("outcome",operation.equals("STOP")?"STOPPED":"RETURNED_TO_CONVERSATION");storage.put(KEY,game);
            storage.put(CoordinationMemory.OUTCOME,game.get("outcome").deepCopy());
        }
    }
    public static JsonObject publicState(Storage storage){
        var game=state(storage);if(game==null)return null;var result=new JsonObject();
        for(String key:List.of("roundId","number","spent","questions","guesses","cluesUsed","declinedClues","inputRoute","agreementRevision","outcome"))
            if(game.has(key))result.add(key,game.get(key).deepCopy());return result;
    }
}
