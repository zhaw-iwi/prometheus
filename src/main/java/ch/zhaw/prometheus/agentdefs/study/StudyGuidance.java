package ch.zhaw.prometheus.agentdefs.study;

import java.util.Locale;
import com.google.gson.JsonObject;
import ch.zhaw.prometheus.agentdefs.core.CoordinationAcceptance;
import ch.zhaw.prometheus.model.Storage;
import ch.zhaw.prometheus.model.coordination.*;
import ch.zhaw.prometheus.model.task.TaskMemory;

/** Read-only robot help. Study assignments and private form values never enter this surface. */
final class StudyGuidance {
    private StudyGuidance() {}
    static String answer(Storage storage,String text) {
        String words=text.strip().toLowerCase(Locale.ROOT).replace('’','\'').replaceAll("[?!.]+$","");
        var phase=CoordinationMemory.stage(storage);
        var draft=CoordinationMemory.agreement(storage,CoordinationMemory.DRAFT);
        var agreement=CoordinationMemory.agreement(storage,CoordinationMemory.AGREEMENT);
        String task=storage.get(StudyCoordinationUpdateAction.REQUIRED_ACTIVITY).getAsString();
        String options=switch(task) {
            case "GUESSING" -> "You keep the object secret. I ask and guess, and you type yes, no or an agreed unknown. Tell me your preferred total question limit.";
            case "SIGN_ANSWERS" -> "I can ask your fictional questions in order and record camera thumb signs. Tell me the questions and which thumb should mean yes.";
            default -> "I can run a fictional check-in using the visible-person count. Tell me when to ask the question and what support to offer.";
        };
        boolean help=words.matches("what can you do( for (me|this activity))?|what are your (capabilities|limits)|where are we( now)?")
                || words.matches("what('s| is) (missing|next)|what (is|are) (our|the) (current )?(state|status|rules)")
                || words.matches("what (are|is) (the )?remaining signs?|what (do i|should i) do( next)?|what remains.*|what next|now what|help( me)?")
                || words.matches("can we change (this|it|the agreement)|how (do|can) i accept.*|what.*accepting the agreement.*");
        boolean assent=CoordinationAcceptance.assent(text);
        if ("GUESSING".equals(task) && (words.equals("maybe") || words.matches(".*(?:use|answer|allow|instead|but) ['\"]?maybe['\"]?.*"))) {
            if(StudyGuessing.game(agreement) && TaskMemory.active(storage)) return "Your pending question is unchanged. The saved answer choices are "+String.join(", ",GuessingContract.parse(agreement.activity()).answers())+". Please type one of them.";
            return "The game supports yes and no, with unknown as an optional third answer. Would you like to include unknown in the proposal?";
        }
        if (!help && !("PREPARATION".equals(phase) && (CoordinationAcceptance.explicit(text)||words.equals("resume")||assent))
                && !(agreement==null && draft==null && assent)) return null;
        if ("CONTEXT_CHECKIN".equals(task) && StudyContext.state(storage)!=null && StudyContext.count(storage)!=1)
            return "The camera needs a current one-person scene. The private conversation is hidden. Wait until one person is visible.";
        if (draft!=null) {
            if (!draft.complete()) return "The proposal still needs clarification. "+(draft.questions().isEmpty()?options:draft.questions().getFirst());
            if (!CoordinationMemory.ready(storage)) return "The proposal is waiting for "+CoordinationSupport.remainingPreparation(storage)+". Lower your hand, then show a remaining sign.";
            return "The proposal is ready. Review the terms. Once your private prediction is saved in the Study guide, tell me if you accept.";
        }
        if ("REFLECTION".equals(phase)) return "The activity ended with "+TaskMemory.text(storage,CoordinationMemory.OUTCOME,"an ending recorded").replace('_',' ').toLowerCase(Locale.ROOT)+". You can reflect on it or explicitly propose a new activity.";
        if (agreement==null) return assent?"We have no saved proposal yet. If you want the terms we discussed written up, say “Prepare that proposal”. Otherwise, tell me which term to change.":options;
        String next="PAUSED".equals(phase)?"Type Resume when ready, or request a change.":"You can answer or ask to change the agreement.";
        if (StudyGuessing.game(agreement)) {
            var game=StudyGuessing.state(storage);
            if(game!=null) return "We have spent "+game.get("questions")+" of "+agreement.activity().get("questionLimit")+" questions. "+pending(game)+next;
        }
        if (StudySigns.task(agreement)) {
            var signs=StudySigns.state(storage);
            return "Question "+signs.get("questions")+" uses "+agreement.activity().get("yesSign").getAsString().toLowerCase(Locale.ROOT).replace('_',' ')+" for yes. "+pending(signs)+next;
        }
        return "The check-in is "+StudyContext.status(StudyContext.state(storage)).toLowerCase(Locale.ROOT).replace('_',' ')+". "+next;
    }
    private static String pending(JsonObject state) {
        return state.has("pending")?"The pending question is “"+state.getAsJsonObject("pending").get("words").getAsString()+"” ":"";
    }
}
