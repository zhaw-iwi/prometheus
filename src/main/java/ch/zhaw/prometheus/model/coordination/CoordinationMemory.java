package ch.zhaw.prometheus.model.coordination;

import java.time.Instant;
import java.util.*;
import com.google.gson.*;
import ch.zhaw.prometheus.model.Storage;
import ch.zhaw.prometheus.model.event.*;
import ch.zhaw.prometheus.model.task.*;

/** Agreements and their evidence live in ordinary inspectable, persisted Storage. */
public final class CoordinationMemory {
    public static final String DRAFT = "coordination.draft", AGREEMENT = "coordination.agreement",
            PREPARED_AFTER = "coordination.preparedAfter", EVIDENCE = "coordination.evidence",
            ACCEPTED_EVIDENCE = "coordination.acceptedEvidence", PREVIOUS_PHASE = "coordination.previousPhase",
            OUTCOME = "coordination.outcome", LOG = "coordination.log", REVIEW = "coordination.review", LAST_CUE = "coordination.lastCue",
            RUN = "coordination.run", OUTCOMES = "coordination.outcomes", LOG_DROPPED = "coordination.logDropped";
    public static final String CONCISE_CONTROLS = "coordination.conciseControls";
    /** Optional definition-owned wording; readiness and acceptance guards still apply. */
    public static final String ACCEPTANCE_INVITATION = "coordination.acceptanceInvitation";
    public static final String GUESSING_STATE = "coordination.guessing";
    public static final String SIGN_STATE = "coordination.signAnswers", SIGN_OBSERVATIONS="coordination.signObservations";
    public static final String CONTEXT_STATE = "coordination.contextCheckIn", STUDY_SCENE="coordination.studyScene";
    private CoordinationMemory() {}
    public static CoordinationAgreement agreement(Storage storage, String key) {
        return storage.containsKey(key) ? CoordinationAgreement.parse(storage.get(key)) : null;
    }
    public static String stage(Storage storage) {
        if (Set.of("FINISHING", "UNCERTAIN").contains(TaskMemory.phase(storage))) return TaskMemory.phase(storage);
        if ("PAUSED".equals(TaskMemory.phase(storage))) return "PAUSED";
        if ("COMPLETED".equals(TaskMemory.phase(storage))) return "REFLECTION";
        if (TaskMemory.active(storage)) return "EXECUTION";
        var draft = agreement(storage, DRAFT);
        if (draft == null) return "CONVERSATION";
        if (!draft.complete()) return "COORDINATION";
        return ready(storage) ? "READY" : "PREPARATION";
    }
    public static boolean ready(Storage storage) {
        var draft = agreement(storage, DRAFT);
        if(draft==null || !draft.complete())return false;
        if(draft.activity()!=null && "SIGN_ANSWERS".equals(draft.activity().get("kind").getAsString()))
            return SignAnswerContract.parse(draft.activity()).prepared(evidence(storage));
        return evidence(storage).size() == draft.checks().size();
    }
    public static String acceptancePrompt(Storage storage) {
        var draft = agreement(storage, DRAFT);
        if (CoordinationSupport.blockedDraft(storage)) return "This proposal needs clarification of unsupported terms before acceptance. We can review a supported alternative; the task is not active.";
        String invitation = TaskMemory.text(storage, ACCEPTANCE_INVITATION, "");
        if (!invitation.isBlank()) return invitation;
        return "The proposal is awaiting your acceptance and is not active."
                + (draft != null && draft.reactions() != null && draft.reactions().firstAction() == TaskSpec.FirstAction.ON_CUE
                    ? " After you accept, show a fresh matching cue; preparation signs do not count as task actions." : "")
                + " Shall we start it now?";
    }
    public static String proposalPrompt(Storage storage) {
        var draft = agreement(storage, DRAFT);
        if (draft.activity()!=null && draft.complete()) return "Proposed task: "+draft.goal()+". "
                +switch(draft.activity().get("kind").getAsString()) {
                    case "GUESSING" -> GuessingContract.parse(draft.activity()).review();
                    case "CONTEXT_CHECKIN" -> ContextCheckInContract.parse(draft.activity()).review();
                    case "SIGN_ANSWERS" -> SignAnswerContract.parse(draft.activity()).review();
                    default -> throw new IllegalArgumentException("Unknown activity");
                }+" "+(ready(storage)?acceptancePrompt(storage):"Complete the agreed demonstrations before acceptance. The task is not active.");
        int count = draft.reactions() == null ? draft.dialogueLimit() : draft.reactions().maxActions();
        String limit = " Limit: " + count + " " + (draft.reactions() == null ? "agent contribution" : "sensor action")
                + (count == 1 ? "" : "s") + (draft.reactions() == null ? ", including questions and feedback" : "") + ". Stop can end earlier.";
        limit += CoordinationSocialContract.proposalCondition(draft);
        if (ready(storage)) return "Proposed task: " + draft.goal() + "." + limit + " " + acceptancePrompt(storage);
        if (!draft.complete()) return "The proposal is not complete yet. " + (draft.questions().isEmpty()
                ? "We still need to agree the goal, roles and success criterion." : draft.questions().getFirst());
        return "Proposed task: " + draft.goal() + "." + limit + " Before acceptance, we need fresh recognition evidence for: "
                + draft.checks().stream().map(check -> check.value().getAsString()).collect(java.util.stream.Collectors.joining(", "))
                + ". The task is not active. I will ask to start after those checks are recognised.";
    }
    public static JsonObject evidence(Storage storage) {
        return storage.containsKey(EVIDENCE) ? storage.get(EVIDENCE).getAsJsonObject().deepCopy() : new JsonObject();
    }
    public static void resetPreparation(Storage storage, Instant now) {
        storage.put(EVIDENCE, new JsonObject());
        storage.put(PREPARED_AFTER, new JsonPrimitive(now.toString()));
    }
    /** Only a fresh observation after this proposal/encounter can discharge a check. No verbal bypass. */
    public static boolean observe(Storage storage, Event event, Instant now) {
        if (!"PREPARATION".equals(stage(storage))) return false;
        var observed = TaskMemory.observed(event);
        Instant boundary = Instant.parse(TaskMemory.text(storage, PREPARED_AFTER, now.toString()));
        if (observed == null || !observed.isAfter(boundary)) return false;
        var draft = agreement(storage, DRAFT); var evidence = evidence(storage); boolean changed = false;
        for (int i = 0; i < draft.checks().size(); i++) {
            String key = Integer.toString(i);
            if (evidence.has(key) || !TaskDecision.matchesObservation(draft.checks().get(i).rule(), event, now)) continue;
            var proof = new JsonObject(); proof.addProperty("observed", observed.toString());
            proof.addProperty("eventId", event.getId() == null ? event.getType() + ":" + observed : event.getId().toString());
            evidence.add(key, proof); changed = true;
        }
        if (changed) storage.put(EVIDENCE, evidence);
        return changed;
    }
    public static void revise(Storage storage) {
        storage.put(TaskMemory.REVISION, new JsonPrimitive(Integer.parseInt(TaskMemory.text(storage, TaskMemory.REVISION, "0")) + 1));
    }
    public static void phase(Storage storage, String phase) { storage.put(TaskMemory.PHASE, new JsonPrimitive(phase)); }
    public static void remove(Storage storage, String... keys) { for (String key : keys) if (storage.containsKey(key)) storage.remove(key); }
    /** Retain completed run outcomes independently of the next task's mutable control. */
    public static void archive(Storage storage) {
        if (!storage.containsKey(OUTCOME)) return;
        var entries = storage.containsKey(OUTCOMES) ? storage.get(OUTCOMES).getAsJsonArray().deepCopy() : new JsonArray();
        String run = TaskMemory.text(storage, RUN, "legacy");
        for (var item : entries) if (item.getAsJsonObject().get("run").getAsString().equals(run)) return;
        var entry = new JsonObject(); entry.addProperty("run", run);
        entry.addProperty("outcome", TaskMemory.text(storage, OUTCOME, "unknown"));
        entry.addProperty("actions", TaskMemory.text(storage, TaskMemory.ACTIONS, "0"));
        if (storage.containsKey("coordination.delivery")) entry.add("delivery", storage.get("coordination.delivery").deepCopy());
        entries.add(entry); while (entries.size() > 8) entries.remove(0); storage.put(OUTCOMES, entries);
    }
    public static String controls(Storage storage) {
        if (storage.containsKey(CONCISE_CONTROLS) && storage.get(CONCISE_CONTROLS).getAsBoolean()) return switch(stage(storage)) {
            case "CONVERSATION" -> "We have not agreed an activity yet. Describe what you would like to do.";
            case "COORDINATION" -> "We are clarifying the activity. It has not started.";
            case "PREPARATION" -> "We still need to check the agreed conditions. The activity has not started.";
            case "READY" -> CoordinationSupport.blockedDraft(storage)
                    ? "The proposal contains unsupported terms. We need to revise these before it can start."
                    : "The proposal is ready for your review and acceptance. It has not started.";
            case "EXECUTION" -> "The agreed activity is running. You can ask to pause, revise or stop it.";
            case "PAUSED" -> "The activity is paused. Your agreed terms and progress are saved. You can resume, revise or stop it.";
            case "FINISHING" -> "The activity is finishing. We are waiting for confirmation of its final response.";
            case "UNCERTAIN" -> "The result is uncertain. We can review what happened; no action will be repeated automatically.";
            default -> "The activity has ended. We can review what happened or agree a new activity.";
        };
        return "Initial state: CONVERSATION. Current state: " + stage(storage) + ". " + switch (stage(storage)) {
            case "CONVERSATION" -> "Explore or propose a task.";
            case "COORDINATION" -> "Clarify missing terms; execution is unavailable.";
            case "PREPARATION" -> "Demonstrate the remaining checks; execution is unavailable.";
            case "READY" -> CoordinationSupport.blockedDraft(storage)
                    ? "Clarify unsupported proposal terms before acceptance; repeated demonstrations cannot fix them."
                    : "Preparation is complete; no further demonstration is needed. Awaiting your acceptance. Start accepts these terms; then an ON_CUE task needs a fresh cue.";
            case "EXECUTION" -> "Pause, stop, revise, or report completion.";
            case "PAUSED" -> "Explicitly resume, revise or stop.";
            case "FINISHING" -> "No further action is allowed. Waiting for final response association and client playback; delivery is not yet confirmed.";
            case "UNCERTAIN" -> "Final delivery is uncertain. No automatic repeat. Reflect, revise, return, or explicitly restart with a fresh budget.";
            default -> "Reflect, revise or explicitly restart the same task.";
        } + " Return to conversation is always available and preserves history. Ambiguous start over needs clarification.";
    }
    public static void record(Storage storage, String operation, String before, Event event, Instant now) {
        var log = storage.containsKey(LOG) ? storage.get(LOG).getAsJsonArray().deepCopy() : new JsonArray();
        var entry = new JsonObject(); entry.addProperty("operation", operation); entry.addProperty("at", now.toString());
        var facts = Map.of("operation", operation, "beforePhase", before, "phase", stage(storage),
                "run", TaskMemory.text(storage, RUN, "none"), "taskOutcome", TaskMemory.text(storage, OUTCOME, "not_established"));
        facts.forEach(entry::addProperty);
        entry.addProperty("revision", TaskMemory.text(storage, TaskMemory.REVISION, "0"));
        entry.addProperty("actions", TaskMemory.text(storage, TaskMemory.ACTIONS, "0"));
        Long position = event == null ? null : event.sourcePosition();
        entry.addProperty("source", event != null && event.getId() != null ? event.getId().toString()
                : position == null ? "unavailable" : "history:" + position);
        if (position != null) entry.addProperty("sourcePosition", position);
        if (event != null) {
            entry.addProperty("eventType", event.getType());
            var observed = TaskMemory.observed(event);
            if (observed != null) entry.addProperty("observed", observed.toString());
        }
        if (Set.of("SENSOR_RUNNING", "SENSOR_COMPLETED", "SENSOR_FINISHING").contains(operation) && storage.containsKey(LAST_CUE))
            entry.add("cue", storage.get(LAST_CUE).deepCopy());
        int dropped = Integer.parseInt(TaskMemory.text(storage, LOG_DROPPED, "0"));
        log.add(entry);
        while (log.size() > 12 || log.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 6000) { log.remove(0); dropped++; }
        storage.put(LOG, log); storage.put(LOG_DROPPED, new JsonPrimitive(dropped));
        ch.zhaw.prometheus.logging.ActivityTrace.coordination(facts, position,
                Integer.parseInt(TaskMemory.text(storage, TaskMemory.REVISION, "0")),
                Integer.parseInt(TaskMemory.text(storage, TaskMemory.ACTIONS, "0")), dropped);
    }
    public static String facts(Storage storage) {
        String prefix = controls(storage) + " Coordination stage: " + stage(storage) + "; actions: " + TaskMemory.text(storage, TaskMemory.ACTIONS, "0")
                + "; outcome: " + TaskMemory.text(storage, OUTCOME, "not established") + ". ";
        String key = storage.containsKey(DRAFT) ? DRAFT : AGREEMENT;
        var agreement = agreement(storage, key);
        if (agreement == null || "CONVERSATION".equals(stage(storage))) return prefix + "No active task. Explore capabilities and possible useful activities.";
        String cue = !key.equals(DRAFT) && storage.containsKey(LAST_CUE)
                ? "Last accepted cue: rule " + storage.get(LAST_CUE).getAsJsonObject().get("rule").getAsInt()
                    + "; output requests do not prove physical execution. " : "";
        return prefix + cue + (key.equals(DRAFT) ? "PROPOSAL, NOT ACTIVE. Recognised preparation checks: " + evidence(storage).keySet()
                + ". " : "Accepted agreement: ") + agreement.json();
    }
    public static void clear(Storage storage) { remove(storage, DRAFT, AGREEMENT, PREPARED_AFTER, EVIDENCE, ACCEPTED_EVIDENCE, PREVIOUS_PHASE, OUTCOME, LOG, LOG_DROPPED, REVIEW, LAST_CUE, RUN, OUTCOMES, GUESSING_STATE, CONTEXT_STATE, STUDY_SCENE, SIGN_STATE, SIGN_OBSERVATIONS, CoordinationRecovery.KEY, CoordinationSupport.LIVE_HELP); }
}
