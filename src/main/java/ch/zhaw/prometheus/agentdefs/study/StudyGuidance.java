package ch.zhaw.prometheus.agentdefs.study;

import ch.zhaw.prometheus.model.Storage;
import ch.zhaw.prometheus.model.coordination.*;
import ch.zhaw.prometheus.model.task.TaskMemory;

/** Public capability help has no task assignment, private forms or secret-card input. */
final class StudyGuidance {
    private StudyGuidance() {}
    static String answer(Storage storage,String text){
        if(!storage.containsKey(StudyCoordinationUpdateAction.REQUIRED_ACTIVITY))return null;
        String words=StudyCoordinationUpdateAction.normalized(text);
        if(!CareGame.unfinished(CareGame.state(storage)) && words.matches(".*\\b(try|demonstrate|test)\\b.*\\b(hand sign|sign)\\b.*"))
            return "You can try a sign before agreeing the game. Select Start camera, lower your hand until a release is recorded, then show thumbs up, thumbs down or an open palm. "
                    +"The browser will report what it recognises. This demonstration uses no game turn or clue and does not configure the sign. You can stop the camera at any time.";
        if(words.equals("did you see that")){
            var game=CareGame.state(storage);
            return game!=null&&game.get("cluesUsed").getAsInt()>0
                    ?"A written clue was supplied. If you could not see the digital movement, you can use the written clue and continue by typing."
                    :"No clue has been supplied in this round. Lower your hand and try again, or type 'A clue please'.";
        }
        if(words.matches("(please )?(demonstrate (a )?clue|(show|give) me (an )?example clue)"))
            return "For an unrelated example, a clue could be: 'It has wheels.' This demonstrates the format; it is not a clue about a game item and uses no turn or clue.";
        if(!words.matches("what can you do( for (me|this activity|this game))?|what are your (capabilities|limits)|help( me)?|what (are|is) (our|the) (current )?(rules|state|status)|what (do i|should i) do( next)?|what next|now what"))return null;
        var draft=CoordinationMemory.agreement(storage,CoordinationMemory.DRAFT);
        if(draft!=null)return draft.complete()?CoordinationMemory.proposalPrompt(storage):"We still need to agree: "+String.join("; ",draft.questions());
        var accepted=CoordinationMemory.agreement(storage,CoordinationMemory.AGREEMENT);
        if(CareGame.task(accepted))return CareGame.terms(storage).review()+" Current state: "+CoordinationMemory.stage(storage)+". "
                +(CareGame.state(storage)==null?"":CareGame.remaining(CareGame.state(storage),CareGame.terms(storage)));
        return "I can keep a familiar item secret while you ask yes/no questions and guess by typing. We can agree a total limit from 3 to 10, written clues on request, whether clues cost a turn, and whether to reveal the answer when the limit is reached or you give up. "
                +"We can also discuss a camera hand sign for one clue and an accompanying digital acknowledgement. Those are optional terms, not automatic. I cannot diagnose or assess anyone's health. "
                +"You can try the game yourself, pause, discuss changes or stop. What rules would you like?";
    }
}
