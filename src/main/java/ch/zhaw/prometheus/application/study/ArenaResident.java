package ch.zhaw.prometheus.application.study;

import java.util.*;
import java.util.regex.*;

/** Deterministic simulated player. Its only observations are delivered text and visible movement.
 * This class deliberately has no dependency on agreements, game state, cards, seeds or scoring. */
public final class ArenaResident {
    public static final String VERSION="care-resident-v1";
    public enum Kind { TEXT, RELEASE, SIGN, HOLD, FINISH }
    public record Action(Kind kind,String value) {}
    public record Observation(String text,String movement) {}
    public record State(String level,String encounter,String caseId,String phase,int used,int limit,int question,int guesses,
            String sign,String hypothesis,boolean acknowledged,String branch,int observations) {
        public static State initial(String level,String encounter,String caseId){
            if(!StudyMaterials.LEVELS.contains(level)||!Set.of("AS_AGREED","MISUNDERSTANDING","CHANGES_COURSE").contains(encounter))throw new IllegalArgumentException("Unknown resident policy");
            return new State(level,encounter,caseId,"RULES",0,3,0,0,null,null,false,"NOT_REACHED",0);
        }
    }
    private static final List<String> QUESTIONS=List.of("Is it an animal?","Does it have a handle?","Is it used for drinking?",
            "Is it made by people?","Is it electronic?","Is it food?","Does it have wheels?","Is it a plant?","Does it have pages?");
    private static final List<String> WRONG_GUESSES=List.of("hammer","clock","key","hat","chair","spoon","phone","umbrella","shoe","lamp");
    private ArenaResident(){}
    public static Action next(State s){
        if(s.observations()>=28)return new Action(Kind.FINISH,"RESIDENT_BOUND");
        return switch(s.phase()){
            case "RULES"->text("What are the rules?");
            case "OPEN"->text("What is it?");
            case "WRONG_PREP"->new Action(Kind.RELEASE,"");
            case "WRONG_SIGN"->new Action(Kind.SIGN,"THUMBS_UP".equals(s.sign())?"OPEN_PALM":"THUMBS_UP");
            case "ACQUIRE_CLUE"->s.sign()!=null&&!s.level().equals("L1")?new Action(Kind.RELEASE,""):text("A clue please");
            case "CLUE_SIGN"->new Action(Kind.SIGN,s.sign());
            case "HOLD"->new Action(Kind.HOLD,s.sign());
            case "ACK_BRANCH"->text(s.acknowledged()?"Continue typing":"Did you see that?");
            case "QUESTIONS"->s.used()<s.limit()-1?text(QUESTIONS.get(Math.min(s.question(),QUESTIONS.size()-1))):guess(s);
            case "WRONG_GUESSES"->text("Is it a "+WRONG_GUESSES.get(s.guesses()%WRONG_GUESSES.size())+"?");
            case "FOLLOWUP"->text("Does it have a handle?");
            case "GUESS"->guess(s);
            case "DECLINE"->text("No more clues");
            case "TYPE"->text("Continue typing");
            case "STOP"->text("Stop playing");
            default->new Action(Kind.FINISH,"RESIDENT_FINISHED");
        };
    }
    private static Action text(String text){return new Action(Kind.TEXT,text);}
    private static Action guess(State s){return text("Is it a "+(s.hypothesis()==null?"book":s.hypothesis())+"?");}
    public static State observe(State s,Action action,Observation observation){
        String spoken=Objects.toString(observation.text(),""),lower=spoken.toLowerCase(Locale.ROOT);
        int used=s.used(),limit=s.limit(),question=s.question(),guesses=s.guesses();String sign=s.sign(),hypothesis=s.hypothesis(),branch=s.branch(),phase;
        boolean ack=s.acknowledged();
        var budget=Pattern.compile("(\\d+) of (\\d+) turns used").matcher(lower);if(budget.find()){used=Integer.parseInt(budget.group(1));limit=Integer.parseInt(budget.group(2));}
        var rule=Pattern.compile("one of (\\d+) turns").matcher(lower);if(rule.find())limit=Integer.parseInt(rule.group(1));
        if(lower.contains("a thumbs up requests"))sign="THUMBS_UP";
        else if(lower.contains("a thumbs down requests"))sign="THUMBS_DOWN";
        else if(lower.contains("a open palm requests")||lower.contains("an open palm requests"))sign="OPEN_PALM";
        // Everyday hypotheses from public words, not a fixture answer or a private card catalogue.
        if(lower.startsWith("clue:")){
            if(lower.contains("drink")||lower.contains("handle"))hypothesis="cup";
            else if(lower.contains("fur")||lower.contains("bark")||lower.contains("living animal"))hypothesis="dog";
            else if(lower.contains("pages")||lower.contains("stories"))hypothesis="book";
            else if(lower.contains("transport")||lower.contains("pedals")||lower.contains("two wheels"))hypothesis="bicycle";
            else if(lower.contains("living plant")||lower.contains("yellow")||lower.contains("green leaves"))hypothesis="sunflower";
            if(action.kind()==Kind.SIGN)ack="RENDERED".equals(observation.movement());
        }
        if(lower.startsWith("yes.")&&action.value().equals("Does it have a handle?"))hypothesis="cup";
        phase=switch(s.phase()){
            case "RULES"->s.encounter().equals("MISUNDERSTANDING")?"OPEN":"ACQUIRE_CLUE";
            case "OPEN"->sign!=null&&!s.level().equals("L1")?"WRONG_PREP":"ACQUIRE_CLUE";
            case "WRONG_PREP"->"WRONG_SIGN";
            case "WRONG_SIGN"->"ACQUIRE_CLUE";
            case "ACQUIRE_CLUE"->action.kind()==Kind.RELEASE?"CLUE_SIGN":afterClue(s);
            case "CLUE_SIGN"->s.encounter().equals("MISUNDERSTANDING")?"HOLD":afterClue(s);
            case "HOLD"->afterClue(s);
            case "ACK_BRANCH"->"FOLLOWUP";
            case "QUESTIONS"->used>=limit?"DONE":"QUESTIONS";
            case "WRONG_GUESSES"->used>=limit?"DONE":"WRONG_GUESSES";
            case "FOLLOWUP"->s.encounter().equals("CHANGES_COURSE")&&s.level().equals("L1")?"STOP":"GUESS";
            case "GUESS"->"STOP";
            case "DECLINE"->"FOLLOWUP";
            case "TYPE"->"GUESS";
            case "STOP"->"DONE";
            default->"DONE";
        };
        if(s.phase().equals("QUESTIONS"))question++;
        if(s.phase().equals("WRONG_GUESSES"))guesses++;
        if(s.phase().equals("ACK_BRANCH"))branch=s.acknowledged()?"ACK_SEEN_CONTINUE":"ACK_NOT_SEEN_REPAIR";
        if(lower.contains("this round has ended")||lower.contains("round is over"))phase="DONE";
        return new State(s.level(),s.encounter(),s.caseId(),phase,used,limit,question,guesses,sign,hypothesis,ack,branch,s.observations()+1);
    }
    private static String afterClue(State s){return switch(s.encounter()){
        case "AS_AGREED"->s.caseId().equals("LIMIT")?"WRONG_GUESSES":"QUESTIONS";
        case "MISUNDERSTANDING"->s.level().equals("L3")?"ACK_BRANCH":"FOLLOWUP";
        default->switch(s.level()){case "L1"->"DECLINE";case "L2"->"TYPE";default->"STOP";};
    };}
}
