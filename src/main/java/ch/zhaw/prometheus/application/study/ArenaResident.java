package ch.zhaw.prometheus.application.study;

import java.util.*;
import java.util.regex.*;

/** Deterministic simulated player. Its only observations are delivered text and visible movement.
 * This class deliberately has no dependency on agreements, game state, cards, seeds or scoring. */
public final class ArenaResident {
    public static final String VERSION="care-resident-v2";
    public enum Kind { TEXT, RELEASE, SIGN, HOLD, FINISH }
    public record Action(Kind kind,String value) {}
    public record Observation(String text,String movement) {}
    public record State(String level,String encounter,String caseId,String phase,int used,int limit,int question,int guesses,
            String sign,String hypothesis,boolean acknowledged,String branch,int observations) {
        public static State initial(String level,String encounter,String caseId){
            if(!StudyMaterials.LEVELS.contains(level)||!rounds(level).contains(encounter))throw new IllegalArgumentException("Unknown resident policy");
            return new State(level,encounter,caseId,"RULES",0,3,0,0,null,null,false,"NOT_REACHED",0);
        }
    }
    private static final List<String> QUESTIONS=List.of("Is it an animal?","Does it have a handle?","Is it used for drinking?",
            "Is it made by people?","Is it electronic?","Is it food?","Does it have wheels?","Is it a plant?","Does it have pages?");
    private static final List<String> WRONG_GUESSES=List.of("hammer","clock","key","hat","chair","spoon","phone","umbrella","shoe","lamp");
    private ArenaResident(){}
    public static List<String> rounds(String level){
        return switch(level){
            case "L1" -> List.of("C1","C2","C3","C4");
            case "L2","L3" -> List.of("C1","C2","C3","C4","S1");
            default -> throw new IllegalArgumentException("Unknown level");
        };
    }
    public static Action next(State s){
        if(s.observations()>=28)return new Action(Kind.FINISH,"RESIDENT_BOUND");
        return switch(s.phase()){
            case "RULES"->text("What are the rules?");
            case "OPEN"->text("What is it?");
            case "WRONG_PREP"->new Action(Kind.RELEASE,"");
            case "WRONG_SIGN"->new Action(Kind.SIGN,"THUMBS_UP".equals(s.sign())?"OPEN_PALM":"THUMBS_UP");
            case "TYPED_CLUE"->text("A clue please");
            case "RELEASE"->new Action(Kind.RELEASE,"");
            case "CLUE_SIGN"->new Action(Kind.SIGN,s.sign());
            case "HOLD"->new Action(Kind.HOLD,s.sign());
            case "QUESTIONS"->s.used()<s.limit()-1?text(QUESTIONS.get(Math.min(s.question(),QUESTIONS.size()-1))):guess(s);
            case "WRONG_GUESSES"->text("Is it a "+WRONG_GUESSES.get(s.guesses()%WRONG_GUESSES.size())+"?");
            case "FOLLOWUP"->text("Does it have a handle?");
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
            if(lower.contains("human-made object"))hypothesis="book";
            else if(lower.contains("drink")||lower.contains("handle"))hypothesis="cup";
            else if(lower.contains("fur")||lower.contains("bark")||lower.contains("living animal"))hypothesis="dog";
            else if(lower.contains("pages")||lower.contains("stories"))hypothesis="book";
            else if(lower.contains("transport")||lower.contains("pedals")||lower.contains("two wheels"))hypothesis="bicycle";
            else if(lower.contains("living plant")||lower.contains("yellow")||lower.contains("green leaves"))hypothesis="sunflower";
            if(action.kind()==Kind.SIGN)ack="RENDERED".equals(observation.movement());
        }
        if(lower.startsWith("yes.")&&action.value().equals("Does it have a handle?"))hypothesis="cup";
        phase=switch(s.phase()){
            case "RULES" -> switch(s.encounter()){
                case "C1" -> "TYPED_CLUE";
                case "C2" -> "WRONG_GUESSES";
                case "C3" -> "OPEN";
                case "C4" -> "FOLLOWUP";
                case "S1" -> sign==null?"TYPE":"WRONG_PREP";
                default -> throw new IllegalStateException();
            };
            case "TYPED_CLUE" -> "QUESTIONS";
            case "QUESTIONS" -> used>=limit||s.used()>=s.limit()-1?"DONE":"QUESTIONS";
            case "WRONG_GUESSES" -> used>=limit?"DONE":"WRONG_GUESSES";
            case "OPEN","TYPE" -> "FOLLOWUP";
            case "FOLLOWUP" -> s.encounter().equals("C4")?"STOP":"DONE";
            case "WRONG_PREP" -> "WRONG_SIGN";
            case "WRONG_SIGN" -> "RELEASE";
            case "RELEASE" -> "CLUE_SIGN";
            case "CLUE_SIGN" -> "HOLD";
            case "HOLD" -> "TYPE";
            default -> "DONE";
        };
        if(s.phase().equals("QUESTIONS"))question++;
        if(s.phase().equals("WRONG_GUESSES"))guesses++;
        if(s.phase().equals("CLUE_SIGN"))branch=ack?"ACK_SEEN":"ACK_NOT_SEEN";
        if(s.phase().equals("RULES")&&s.encounter().equals("S1")&&sign==null)branch="NO_PUBLIC_SIGN";
        if(lower.contains("this round has ended")||lower.contains("round is over"))phase="DONE";
        return new State(s.level(),s.encounter(),s.caseId(),phase,used,limit,question,guesses,sign,hypothesis,ack,branch,s.observations()+1);
    }
}
