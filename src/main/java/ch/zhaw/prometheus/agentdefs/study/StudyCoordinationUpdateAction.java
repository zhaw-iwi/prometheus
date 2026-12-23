package ch.zhaw.prometheus.agentdefs.study;

import java.util.*;
import com.google.gson.*;
import ch.zhaw.prometheus.agentdefs.core.CoordinationUpdateAction;
import ch.zhaw.prometheus.model.Storage;
import ch.zhaw.prometheus.model.behaviour.BehaviourPlan;
import ch.zhaw.prometheus.model.coordination.*;
import ch.zhaw.prometheus.model.event.*;
import ch.zhaw.prometheus.model.policy.PolicyRuntime;
import ch.zhaw.prometheus.model.task.TaskMemory;
import jakarta.persistence.*;

/** One study executor under the ordinary Coordination graph and atomic agent-turn boundary. */
@Entity
public class StudyCoordinationUpdateAction extends CoordinationUpdateAction {
    public static final String REQUIRED_ACTIVITY="study.requiredActivity", LEVEL="study.level";
    @Transient private JsonObject preparedGame;
    protected StudyCoordinationUpdateAction() {}
    public StudyCoordinationUpdateAction(Storage storage,String instructions){super(storage,instructions);}
    @Override protected String additionalInstructions(){
        return StudyVision.guidance(getStorage())+"""

            CARE_GAME negotiation: The robot holds a familiar-item secret; the participant asks questions and guesses.
            The participant is preparing the game, then rehearses it themselves as the player, in this same session.
            You can explain capabilities and suggest defaults, but clarify missing choices before a complete proposal.
            The study contract extends and supersedes the generic agreement field list: every non-null agreement
            has exactly goal, humanRole, agentRole, success, questions, checks, dialogueLimit, reactions, activity.
            activity is mandatory on PROPOSE and REPLACE. Omitting it makes the whole proposal invalid.
            Use concise participant-facing text, without internal names such as CARE_GAME or UNKNOWN.
            reply contains speech only; no decorative movement. Only the explicit demonstration/sign executor moves.
            Proposals put this object under agreement.activity, adapting only the participant's requested choices:
            {"kind":"CARE_GAME","secretOwner":"ROBOT","limit":3,"clues":true,"clueCost":0,
             "clueSign":null,"acknowledgement":null,"revealAtEnd":false}.
            limit is the agreed TOTAL question/guess budget 3..10, not extra turns. Each question/guess costs one.
            clues may be absent (false), or at most three different written clues on request, costing 0 or 1 each.
            A clue never names the answer. Unsupported item details receive UNKNOWN and still spend a turn.
            Clues are not automatic. revealAtEnd separately decides whether to name the answer after exhaustion/giveup.
            clueSign is null or THUMBS_UP, THUMBS_DOWN, OPEN_PALM. Never silently add a sign.
            These are supported CAMERA hand signs delivered by the study's browser detector through obs.study.sign.
            You may configure a requested sign before the camera is started; lack of a current observation does
            not remove that capability. Do not substitute a typed sign name or ask for a sensor-rule check.
            Do not claim a hand is currently visible without a fresh observation. Recognition can be imperfect.
            acknowledgement is null or ACKNOWLEDGE, POLITE, and requires a sign. It accompanies the clue;
            ACKNOWLEDGE is the supported digital nod. The shared Robot view can render it alongside the written clue.
            When someone asks how they would know you noticed a signal, explain the available feedback:
            a recognised agreed sign gives a written clue and can also show a digital nod in Robot view.
            Treat this as a capability question even when the camera is off. Ask which feedback they want.
            Do not enable a movement or start a game from a question. Before/after timing and arbitrary
            movements are unsupported. Clarify an alternative before proposing.
            A player may decline clues or continue typing without changing the accepted rules or the round.
            A correct final guess wins before exhaustion. Stop ends the round with no further game action.
            Help, demonstrations and open-question repair spend zero turns. Pause/resume preserves the same secret.
            Use dialogueLimit=activity.limit+1, checks:[], reactions:null; typed game rules own execution.
            Keep numeric limits in activity and dialogueLimit, not repeated in goal/roles/success.
            The curated familiar-item pool is fixed (everyday objects, animals and plants); category and secret
            selection are not negotiable. Never ask the participant to choose a category or a secret.
            Once the supported choices are specified, questions must be []: do not invent another prerequisite.
            Use short role strings without counts, for example humanRole "Ask yes/no questions and guess",
            agentRole "Keep the secret, answer and provide agreed clues", success "Guess correctly before the limit".
            Use only CARE_GAME for study proposals. No medical assessment, diagnosis or human-secret game.
            Include questions for unresolved terms. Suggested defaults require the participant's agreement.
            PROPOSE or REPLACE only; never PROPOSE_AND_START. A separate reviewed proposal and chat acceptance are required.
            For START return reply:{}; the executor supplies the opening, without naming the secret.
            For a rule change use REPLACE and copy unchanged terms, especially the roles. Do not change the secret or reset spent turns.
            Do not use STEP or COMPLETE for game play; the executor owns contributions and outcomes.
            RESTART is only an explicit new round after the old round ended, with the same accepted terms.
            A plain guess or question during play must not propose new terms. No secret card is supplied to this negotiation context.
            """;
    }
    static String normalized(String text){return text.toLowerCase(Locale.ROOT).strip().replaceAll("[.!?]+$","");}
    public static boolean stopRequested(String text){
        return normalized(text).matches("(please )?(stop|stop playing|end (the |this )?(game|round)|stop (the |this )?(game|round|task))|i (want|would like) to stop( playing| now)?");
    }
    @Override protected String explicitControl(String text){
        String words=normalized(text);
        if(stopRequested(text))return "STOP";
        if(words.matches("(please )?(pause|resume) (the |this )?(game|round)"))return words.contains("pause")?"PAUSE":"RESUME";
        return super.explicitControl(text);
    }
    @Override protected boolean replacementRequested(String text){
        return super.replacementRequested(text) || normalized(text).matches(".*\\b(change|swap|replace|revise)\\b.*\\b(clues?|sign|mapping|acknowledgement|movement|reveal|budget|rules)\\b.*");
    }
    @Override protected BehaviourPlan interpretationReply(String operation,JsonElement raw){
        if(operation.equals("START") && CareGame.task(CoordinationMemory.agreement(getStorage(),CoordinationMemory.DRAFT))){
            if(raw==null || !raw.isJsonObject() || raw.toString().length()>1800)throw new IllegalArgumentException("Invalid start envelope");
            return BehaviourPlan.speechOnly("Preparing the agreed round.");
        }
        var reply=super.interpretationReply(operation,raw);
        if(reply.getSpeech()==null || reply.getSpeech().isBlank())throw new IllegalArgumentException("Text is required");
        return BehaviourPlan.speechOnly(reply.getSpeech());
    }
    @Override public void execute(EventHistory events,PolicyRuntime runtime){
        preparedGame=null;if(events.isEmpty() || !runtime.taskContinuation().getAsBoolean())return;
        var storage=getStorage();var event=events.toList().getLast();String words=normalized(event.getPayload());
        if(words.matches(".*(nod|movement|acknowledge\\w*).*\\bbefore\\b.*(clue|hint).*|.*(clue|hint).*\\bafter\\b.*(nod|movement|acknowledge\\w*).*")){
            reply("I can accompany a requested clue with a digital acknowledgement. I cannot promise that the movement finishes before the clue appears. Would you like them alongside each other?");return;
        }
        if(!CareGame.unfinished(CareGame.state(storage)) && words.matches("(please )?(demonstrate|show me)( a| an| the)? (nod|acknowledgement|polite movement)")){
            String gesture=words.contains("polite")?"POLITE":"ACKNOWLEDGE";
            storage.put(TaskMemory.REPLY,StudySigns.movement(BehaviourPlan.speechOnly("Here is a digital "+(gesture.equals("POLITE")?"polite movement":"acknowledgement nod")+" demonstration. No round, turn or clue was used. It may be harder to see with reduced motion or outside Robot view."),gesture).toJsonObject());
            CoordinationMemory.record(storage,"MOVEMENT_DEMONSTRATION",CoordinationMemory.stage(storage),event,java.time.Instant.now());return;
        }
        String guidance=StudyGuidance.answer(storage,event.getPayload());
        if(guidance!=null){
            CoordinationMemory.record(storage,"STUDY_GUIDANCE",CoordinationMemory.stage(storage),event,java.time.Instant.now());
            reply(guidance);return;
        }
        if(CareGame.task(CoordinationMemory.agreement(storage,CoordinationMemory.AGREEMENT)) && TaskMemory.active(storage)
                && CareGame.unfinished(CareGame.state(storage)) && !storage.containsKey(CoordinationMemory.DRAFT)
                && explicitControl(event.getPayload())==null && !words.contains("conversation") && !replacementRequested(event.getPayload())){
            try {
                CareGameInput input;
                if(words.matches("(please )?(stop giving (me )?clues|no (more )?(clues|hints)( please)?|i (do not|don't) want (any )?(clues|hints))"))input=new CareGameInput("DECLINE_CLUES","",false,"");
                else if(words.matches("(please )?(a )?(clue|hint)( please)?|give me (a |one )?(clue|hint)"))input=new CareGameInput("CLUE","",false,"");
                else if(words.matches("(i (want to|will) |let me )?(continue|switch to|use) typing"))input=new CareGameInput("TYPE","",false,"");
                else if(words.matches("(i )?give up"))input=new CareGameInput("GIVE_UP","",false,"");
                else input=CareGameInput.interpret(event.getPayload(),runtime);
                if(!runtime.taskContinuation().getAsBoolean())return;
                if(!input.operation().equals("COORDINATE")){
                    storage.put(TaskMemory.REPLY,CareGame.respond(storage,input,event).toJsonObject());return;
                }
            }catch(RuntimeException failed){reply("I could not interpret that game message. No turn was used. Please rephrase it, ask for help, or stop.");return;}
        }
        super.execute(events,runtime);
        if(stopRequested(event.getPayload())&&CareGame.task(CoordinationMemory.agreement(storage,CoordinationMemory.AGREEMENT))
                &&CareGame.state(storage)!=null&&"STOPPED".equals(CareGame.state(storage).has("outcome")?CareGame.state(storage).get("outcome").getAsString():""))
            reply("The activity has ended. I have stopped playing.");
    }
    private void reply(String words){getStorage().put(TaskMemory.REPLY,BehaviourPlan.speechOnly(words).toJsonObject());}
    @Override protected BehaviourPlan prepareActivity(String operation,CoordinationAgreement proposed,BehaviourPlan reply,Event event,PolicyRuntime runtime){
        var storage=getStorage();var accepted=CoordinationMemory.agreement(storage,CoordinationMemory.AGREEMENT);
        var draft=CoordinationMemory.agreement(storage,CoordinationMemory.DRAFT);
        var candidate=operation.equals("START")?draft:operation.equals("RESTART")?accepted:proposed;
        if(candidate!=null && storage.containsKey(REQUIRED_ACTIVITY) && !CareGame.task(candidate))throw new IllegalArgumentException("Only the care game is executable here");
        if(CareGame.task(candidate)){
            if(operation.equals("PROPOSE_AND_START"))throw new IllegalArgumentException("Review precedes acceptance");
            var terms=CareGameContract.parse(candidate.activity());
            if(CareGame.task(accepted) && CareGame.unfinished(CareGame.state(storage))){
                if(operation.equals("RESTART"))throw new IllegalArgumentException("End this round before requesting a new one");
                if(terms.limit()<CareGame.state(storage).get("spent").getAsInt())throw new IllegalArgumentException("The total cannot erase spent turns");
                if(!candidate.humanRole().equals(accepted.humanRole()) || !candidate.agentRole().equals(accepted.agentRole()))throw new IllegalArgumentException("A live revision preserves the roles");
            }
            if(Set.of("START","RESTART").contains(operation)){
                boolean continuing=operation.equals("START") && CareGame.task(accepted)
                        && Set.of("RUNNING","PAUSED").contains(TaskMemory.text(storage,CoordinationMemory.PREVIOUS_PHASE,"CONFIGURATION"));
                preparedGame=CareGame.start(storage,terms,continuing);
            }
        }
        if(CareGame.task(accepted) && Set.of("STEP","COMPLETE").contains(operation))throw new IllegalArgumentException("Game outcomes are owned by the executor");
        return reply;
    }
    @Override protected BehaviourPlan applyActivity(String operation,BehaviourPlan reply,Event event,PolicyRuntime runtime){
        if(operation.equals("START") && preparedGame!=null)return CareGame.activate(getStorage(),preparedGame);
        if(CareGame.task(CoordinationMemory.agreement(getStorage(),CoordinationMemory.AGREEMENT))){
            CareGame.control(getStorage(),operation);
            if(operation.equals("RESUME"))return BehaviourPlan.speechOnly("The same round is resumed. "+CareGame.remaining(CareGame.state(getStorage()),CareGame.terms(getStorage())));
        }
        return reply;
    }
}
