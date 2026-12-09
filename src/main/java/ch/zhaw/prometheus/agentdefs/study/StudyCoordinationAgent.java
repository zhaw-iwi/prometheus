package ch.zhaw.prometheus.agentdefs.study;

import java.util.List;
import org.springframework.stereotype.Component;
import ch.zhaw.prometheus.agentdefs.*;
import ch.zhaw.prometheus.agentdefs.core.CoordinationAgent;
import ch.zhaw.prometheus.model.Agent;
import ch.zhaw.prometheus.model.behaviour.BehaviourPlan;
import ch.zhaw.prometheus.model.event.Event;
import ch.zhaw.prometheus.model.interaction.AgentInteractionProfile;
import ch.zhaw.prometheus.model.task.*;

/** Study-specific presentation; agreement authority remains in the shared runtime. */
@Component
public class StudyCoordinationAgent extends CoordinationAgent {
    public static final String KEY = "study.coordination";
    public static final String ACCEPTANCE_INVITATION = "Review the proposal and save your private prediction in the study form. "
            + "Then, if you agree, tell me in the conversation that you accept. The activity has not started yet.";
    public static final String VOICE = """
            You are the Coordination Assistant in an English text-based research study.
            Use concise, respectful, neutral language. Do not claim to be a clinician or a physical robot.
            Help the participant specify an achievable activity, clarify roles and conditions, review an agreement,
            and deliberately accept or revise it. Ask one meaningful missing question at a time.
            Reply in text only. There is no microphone, voice output, gaze tracking or physical action. The cockpit can render a digital robot.
            Visual observations may come from browser detectors or disclosed synthetic fixtures; follow the session mode.
            Never equate a facial-expression estimate with feelings or a visible-person count with identity or privacy.
            Do not claim access to private forms or a secret chosen by the participant. Do not invent their preferences.
            Distinguish a proposal, accepted terms, generated output, and a participant-reported outcome.
            Capability limits are part of negotiation. Do not promise unsupported execution.
            """;
    @Override public String key() { return KEY; }
    @Override public boolean externalRealtimeSpeech() { return false; }
    @Override protected ch.zhaw.prometheus.agentdefs.core.CoordinationUpdateAction createUpdateAction(
            ch.zhaw.prometheus.model.Storage storage,String instructions) {
        return new StudyCoordinationUpdateAction(storage,instructions);
    }
    @Override protected void addActivityTransitions(java.util.Collection<TaskState> states,ch.zhaw.prometheus.model.Storage storage,TaskState routing) {
        var action=new StudySceneAction(storage);
        var decision=new ch.zhaw.prometheus.model.commons.decisions.LatestEventTypeDecision(Event.TYPE_HUMAN_PRESENCE);
        for(var state:states){state.addTransition(new ch.zhaw.prometheus.model.Transition(decision,action,routing));
            state.addTransition(new ch.zhaw.prometheus.model.Transition(new ch.zhaw.prometheus.model.commons.decisions.LatestEventTypeDecision(StudyVision.EVENT),action,routing));}
        var signAction=new StudySignAction(storage);
        var signDecision=new ch.zhaw.prometheus.model.commons.decisions.LatestEventTypeDecision(StudySigns.EVENT);
        for(var state:states)state.addTransition(new ch.zhaw.prometheus.model.Transition(signDecision,signAction,routing));
    }
    @Override public Agent createAgent() {
        var agent=createAgent("Coordination Assistant", "Text-based task agreement and revision for the online study.",
                VOICE, AgentInteractionProfile.of(List.of(Event.TYPE_USER_UTTERANCE,Event.TYPE_HUMAN_PRESENCE,StudySigns.EVENT,StudyVision.EVENT),
                        List.of(AgentInteractionProfile.MODALITY_SPEECH), List.of("study.hri", "study.text")), false, false);
        ((TaskPolicy)agent.getCurrentState().ownPolicy()).storage().put(
                ch.zhaw.prometheus.model.coordination.CoordinationMemory.CONCISE_CONTROLS,new com.google.gson.JsonPrimitive(true));
        ((TaskPolicy)agent.getCurrentState().ownPolicy()).storage().put(
                ch.zhaw.prometheus.model.coordination.CoordinationMemory.ACCEPTANCE_INVITATION,new com.google.gson.JsonPrimitive(ACCEPTANCE_INVITATION));
        return agent;
    }
    @Override public AgentCreationResult createInstance(AgentCreationContext context) {
        return createInstance(context, "Describe what you would like me to do in this activity, in your own words. We’ll agree the details before starting.");
    }
    public AgentCreationResult createInstance(AgentCreationContext context, String opening) {
        var agent = createAgent();
        ((TaskPolicy) agent.getCurrentState().ownPolicy()).storage().put(TaskMemory.REPLY,
                BehaviourPlan.speechOnly(opening).toJsonObject());
        return new AgentCreationResult(agent, agent.start(context.runtime()));
    }
}
