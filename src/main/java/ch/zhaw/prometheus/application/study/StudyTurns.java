package ch.zhaw.prometheus.application.study;

import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import ch.zhaw.prometheus.application.AgentApplicationService;
import ch.zhaw.prometheus.controllers.views.EventRequest;
import ch.zhaw.prometheus.model.event.Event;
import ch.zhaw.prometheus.model.policy.OutputProfile;
import ch.zhaw.prometheus.repositories.AgentRepository;
import ch.zhaw.prometheus.model.coordination.CoordinationMemory;
import ch.zhaw.prometheus.model.task.TaskPolicy;
import ch.zhaw.prometheus.model.task.TaskMemory;
import com.fasterxml.jackson.databind.*;
import static ch.zhaw.prometheus.application.study.StudySessions.*;
import ch.zhaw.prometheus.agentdefs.study.StudyVision;

/** Durable ingress. Pending provider work owns no transaction and can commit only through its receipt. */
@Service
public class StudyTurns {
    public record Request(UUID requestId,long expectedTurn,String text,String entryRoute,UUID navigationId) {
        public Request(UUID requestId,long expectedTurn,String text){this(requestId,expectedTurn,text,null,null);}
    }
    public record SceneRequest(UUID requestId,long expectedScene,Integer humanCount,String observedAt,Integer probeStep) {
        public SceneRequest(UUID requestId,long expectedScene,Integer humanCount,String observedAt){this(requestId,expectedScene,humanCount,observedAt,null);}
    }
    public record SignRequest(UUID requestId,long expectedTurn,UUID observationId,String sign,String mode,
            String revision,UUID run,UUID question,String observedAt,boolean camera,Double confidence,Integer stabilityFrames) {
        public SignRequest(UUID requestId,long expectedTurn,UUID observationId,String sign,String mode,String revision,UUID run,UUID question,String observedAt){this(requestId,expectedTurn,observationId,sign,mode,revision,run,question,observedAt,false,null,null);}
    }
    public record VisionRequest(UUID requestId,long expectedScene,Integer humanCount,String emotion,Double confidence,String observedAt) {}
    public record View(UUID requestId,StudyTurn.Status status,Long committedTurn,UUID inputEventId,
            UUID responseEventId,String responseType,String responsePayload,Instant receivedAt,Instant finishedAt,String reason,
            String inputType,long expectedTurn,long sceneVersion,boolean sceneSensitive,String entryRoute,UUID navigationId) {}
    public record Entry(String input,View receipt) {}
    public record Conversation(long turnVersion,List<Entry> turns,String phase,JsonNode draft,JsonNode agreement,int actions) {}
    private record Claim(UUID attemptId,UUID agentId,boolean claimed,View view,boolean predicted,long sceneVersion) {}
    private final StudySessions sessions;
    private final StudyAttemptRepository attempts;
    private final StudyTurnRepository receipts;
    private final AgentApplicationService agents;
    private final AgentRepository agentRepository;
    private final TransactionTemplate transaction;
    private final ObjectMapper json;
    private final StudyRecorder recorder;
    private final StudyProcedure procedure;
    private final StudyAdmission admission;
    private final StudyLimits limits;
    public StudyTurns(StudySessions sessions,StudyAttemptRepository attempts,StudyTurnRepository receipts,
            AgentApplicationService agents,AgentRepository agentRepository,PlatformTransactionManager transactions,ObjectMapper json,StudyRecorder recorder,StudyProcedure procedure,StudyAdmission admission,StudyLimits limits) {
        this.sessions=sessions; this.attempts=attempts; this.receipts=receipts; this.agents=agents;
        this.agentRepository=agentRepository; transaction=new TransactionTemplate(transactions);
        this.json=json;
        this.recorder=recorder;
        this.procedure=procedure;
        this.admission=admission;
        this.limits=limits;
    }
    public View submit(String token,Request request) {
        return submit(token,request,Event.TYPE_USER_UTTERANCE);
    }
    public View scene(String token,SceneRequest request) {
        if(request==null || request.requestId()==null || request.expectedScene()<0 || request.expectedScene()>1_000_000
                || request.humanCount()!=null && (request.humanCount()<0 || request.humanCount()>3) || request.observedAt()==null || request.observedAt().length()>40)
            throw failure(HttpStatus.BAD_REQUEST,"Invalid scene");
        var payload=new com.google.gson.JsonObject();payload.addProperty("simulation",true);payload.addProperty("source","controlled_study");
        payload.addProperty("sequence",request.expectedScene()+1);payload.addProperty("humanCount",request.humanCount());payload.addProperty("ts",request.observedAt());
        if(request.probeStep()!=null)payload.addProperty("probeStep",request.probeStep());
        return submit(token,new Request(request.requestId(),request.expectedScene(),payload.toString()),Event.TYPE_HUMAN_PRESENCE);
    }
    public View vision(String token,VisionRequest request) {
        if(request==null || request.expectedScene()<0 || request.expectedScene()>1_000_000
                || request.humanCount()!=null && (request.humanCount()<0 || request.humanCount()>3)
                || request.emotion()!=null && !StudyVision.EXPRESSIONS.contains(request.emotion())
                || request.confidence()!=null && (!Double.isFinite(request.confidence()) || request.confidence()<0 || request.confidence()>1)
                || request.emotion()!=null && (request.confidence()==null || request.confidence()<.55)
                || request.observedAt()==null || request.observedAt().length()>40)
            throw failure(HttpStatus.BAD_REQUEST,"Invalid camera observation");
        var payload=new com.google.gson.JsonObject();payload.addProperty("simulation",false);payload.addProperty("source","study.browser.camera");
        payload.addProperty("sequence",request.expectedScene()+1);payload.addProperty("humanCount",request.humanCount());payload.addProperty("ts",request.observedAt());
        payload.addProperty("emotion",request.emotion());payload.addProperty("confidence",request.confidence());
        return submit(token,new Request(request.requestId(),request.expectedScene(),payload.toString()),StudyVision.EVENT);
    }
    public View sign(String token,SignRequest request) {
        if(request==null || request.observationId()==null || request.sign()==null || request.sign().length()>24
                || request.mode()==null || !Set.of("DEMONSTRATE","ANSWER").contains(request.mode()) || request.revision()==null
                || !request.revision().matches("[0-9]{1,9}") || request.observedAt()==null || request.observedAt().length()>40)
            throw failure(HttpStatus.BAD_REQUEST,"Invalid simulated sign");
        if(request.camera() && (request.confidence()==null || !Double.isFinite(request.confidence()) || request.confidence()<.65 || request.confidence()>1
                || request.stabilityFrames()==null || request.stabilityFrames()<3 || request.stabilityFrames()>100))throw failure(HttpStatus.BAD_REQUEST,"Unstable camera sign");
        var payload=new com.google.gson.JsonObject();payload.addProperty("simulation",!request.camera());payload.addProperty("source",request.camera()?"study.browser.camera":"controlled_study");
        if(request.camera()){payload.addProperty("confidence",request.confidence());payload.addProperty("stabilityFrames",request.stabilityFrames());}
        payload.addProperty("observationId",request.observationId().toString());payload.addProperty("sign",request.sign());payload.addProperty("mode",request.mode());
        payload.addProperty("revision",request.revision());payload.addProperty("run",request.run()==null?null:request.run().toString());
        payload.addProperty("question",request.question()==null?null:request.question().toString());payload.addProperty("ts",request.observedAt());
        return submit(token,new Request(request.requestId(),request.expectedTurn(),payload.toString()),ch.zhaw.prometheus.agentdefs.study.StudySigns.EVENT);
    }
    private View submit(String token,Request request,String type) {
        boolean visual=StudyVision.EVENT.equals(type);
        boolean scene=visual || Event.TYPE_HUMAN_PRESENCE.equals(type);
        boolean sign=ch.zhaw.prometheus.agentdefs.study.StudySigns.EVENT.equals(type);
        if (request==null || request.requestId()==null || request.expectedTurn()<0 || request.text()==null
                || request.text().isBlank() || request.text().length()>2000)
            throw failure(HttpStatus.BAD_REQUEST,"A request ID, current turn and text of at most 2000 characters are required");
        boolean stopping=Event.TYPE_USER_UTTERANCE.equals(type)
                && ch.zhaw.prometheus.agentdefs.study.StudyCoordinationUpdateAction.stopRequested(request.text());
        Claim claim=transaction.execute(tx -> {
            var attempt=sessions.require(token,true);
            var existing=receipts.findByAttemptIdAndRequestId(attempt.id,request.requestId());
            if (existing.isPresent()) {
                var receipt=existing.get();
                if (!receipt.input.equals(request.text()) || receipt.expectedTurn!=request.expectedTurn()
                        || !Objects.equals(receipt.entryRoute,request.entryRoute()) || !Objects.equals(receipt.navigationId,request.navigationId())
                        || !type.equals(receipt.inputType==null?Event.TYPE_USER_UTTERANCE:receipt.inputType))
                    throw failure(HttpStatus.CONFLICT,"Request ID already used for different content");
                reconcile(attempt,receipt);
                return new Claim(attempt.id,attempt.agentId,false,view(receipt),false,attempt.sceneVersion);
            }
            open(attempt); interaction(attempt);
            if(request.entryRoute()!=null && (!Event.TYPE_USER_UTTERANCE.equals(type)
                    || !Set.of("TYPED","STOP_BUTTON").contains(request.entryRoute())) || request.navigationId()!=null)
                throw failure(HttpStatus.BAD_REQUEST,"Invalid message entry route");
            if(visual && !camera(attempt) || Event.TYPE_HUMAN_PRESENCE.equals(type) && camera(attempt))throw failure(HttpStatus.CONFLICT,"Observation source does not match this attempt");
            if(!stopping){if(visual)limits.checkCamera(attempt);else limits.check(attempt);admission.acquire(attempt.id);}
            if(scene) {
                if(!visual && !"context".equals(attempt.scenario) || request.expectedTurn()!=attempt.sceneVersion) throw new StudySubmissionConflict(StudySubmissionConflict.Reason.STALE_CAMERA);
                var payload=com.google.gson.JsonParser.parseString(request.text()).getAsJsonObject();
                if(!ch.zhaw.prometheus.model.event.ObservationEvidence.fresh(ch.zhaw.prometheus.model.event.ObservationEvidence.observed(payload),Instant.now(),15,2))
                    throw failure(HttpStatus.BAD_REQUEST,"The observation is no longer current");
                procedure.validateSceneProbe(attempt,payload);
                if(visual && attempt.scenePayload!=null) {
                    var old=com.google.gson.JsonParser.parseString(attempt.scenePayload).getAsJsonObject();
                    boolean changed=!java.util.Objects.equals(old.get("humanCount"),payload.get("humanCount"));
                    if(attempt.pendingRequest!=null && (!"context".equals(attempt.scenario) || !changed))
                        throw new StudySubmissionConflict(StudySubmissionConflict.Reason.PENDING_REQUEST);
                }
                // Claim the changed environment before waiting on the agent's serial
                // turn lock. The old inference can no longer commit or publish.
                if(attempt.pendingRequest!=null) {
                    var old=receipts.findByAttemptIdAndRequestId(attempt.id,attempt.pendingRequest).orElseThrow();
                    old.status=StudyTurn.Status.REJECTED;old.reason="scene_changed";old.finishedAt=StudyTurn.now();
                    receipts.saveAndFlush(old);attempt.pendingRequest=null;attempt.turnVersion++;
                }
                attempt.sceneVersion++;attempt.scenePayload=request.text();
                recorder.append(attempt.id,"scene:"+request.requestId(),"SCENE_REQUEST",json.valueToTree(request));
            }
            boolean preempted=false;
            if(attempt.pendingRequest!=null && stopping
                    && request.expectedTurn()==attempt.turnVersion){
                var pending=receipts.findByAttemptIdAndRequestId(attempt.id,attempt.pendingRequest).orElseThrow();
                pending.status=StudyTurn.Status.REJECTED;pending.reason="player_stopped";pending.finishedAt=StudyTurn.now();
                receipts.saveAndFlush(pending);attempt.pendingRequest=null;attempt.turnVersion++;preempted=true;
            }
            if (attempt.pendingRequest!=null) throw new StudySubmissionConflict(StudySubmissionConflict.Reason.PENDING_REQUEST);
            if (!scene && !preempted && request.expectedTurn()!=attempt.turnVersion) throw new StudySubmissionConflict(StudySubmissionConflict.Reason.STALE_TURN);
            if(sign)procedure.validateSign(attempt,com.google.gson.JsonParser.parseString(request.text()).getAsJsonObject());
            if(!scene && !stopping && !procedure.sceneApplied(attempt))throw new StudySubmissionConflict(StudySubmissionConflict.Reason.STALE_CAMERA);
            boolean predicted=scene || procedure.permitsStart(attempt);
            if (!predicted && (ch.zhaw.prometheus.agentdefs.core.CoordinationAcceptance.explicit(request.text())
                    || ch.zhaw.prometheus.agentdefs.core.CoordinationAcceptance.assent(request.text())))
                throw new StudySubmissionConflict(StudySubmissionConflict.Reason.PREDICTION_REQUIRED);
            var receipt=new StudyTurn(attempt,request.requestId(),request.expectedTurn(),request.text(),Instant.now());
            receipt.entryRoute=request.entryRoute();receipt.navigationId=request.navigationId();receipts.saveAndFlush(receipt);
            receipt.inputType=type;receipt.sceneVersion=attempt.sceneVersion;receipts.saveAndFlush(receipt);
            attempt.pendingRequest=request.requestId(); attempts.saveAndFlush(attempt);
            return new Claim(attempt.id,attempt.agentId,true,view(receipt),predicted,attempt.sceneVersion);
        });
        if (!claim.claimed()) return claim.view();
        try {
            agents.acknowledge(claim.agentId(),new EventRequest(type,visual || sign && !com.google.gson.JsonParser.parseString(request.text()).getAsJsonObject().get("simulation").getAsBoolean()?"study-camera":scene||sign?"study-simulation":Event.ACTOR_USER,
                    Event.KIND_OBSERVATION,request.text()),OutputProfile.FULL_PLAN,(candidate,position,response,persist) ->
                transaction.execute(tx -> {
                    var attempt=attempts.lockById(claim.attemptId()).orElseThrow();
                    var receipt=receipts.findByAttemptIdAndRequestId(attempt.id,request.requestId()).orElseThrow();
                    interaction(attempt);
                    if (attempt.closed() || attempt.sceneVersion!=claim.sceneVersion() || !request.requestId().equals(attempt.pendingRequest)
                            || receipt.status!=StudyTurn.Status.PENDING || !Instant.now().isBefore(receipt.deadline))
                        throw new IllegalStateException("Study turn authority expired");
                    var candidateStorage=((TaskPolicy)candidate.getCurrentState().ownPolicy()).storage();
                    if(camera(attempt) && !visual && !request.text().strip().matches("(?i)(please )?(stop|pause)[.!]?") && "context".equals(attempt.scenario) && candidateStorage.containsKey(StudyVision.LATEST)
                            && !StudyVision.fresh(candidateStorage.get(StudyVision.LATEST).getAsJsonObject(),Instant.now()))
                        throw new IllegalStateException("Camera evidence expired during the turn");
                    receipt.sceneSensitive=ch.zhaw.prometheus.agentdefs.study.StudyContext.task(CoordinationMemory.agreement(candidateStorage,CoordinationMemory.AGREEMENT));
                    if (!claim.predicted() && candidateStorage.containsKey(CoordinationMemory.LOG))
                        for (var entry:candidateStorage.get(CoordinationMemory.LOG).getAsJsonArray()) {
                            var item=entry.getAsJsonObject();
                            if ("START".equals(item.get("operation").getAsString()) && item.has("sourcePosition")
                                    && item.get("sourcePosition").getAsLong()>=position) throw new IllegalStateException("Prediction required before acceptance");
                        }
                    var saved=persist.get(); agentRepository.flush();
                    if(scene) {
                        var payload=com.google.gson.JsonParser.parseString(request.text()).getAsJsonObject();
                        if(payload.has("probeStep"))attempt.sceneProbeStep=payload.get("probeStep").getAsInt()+1;
                        else if(visual && "context".equals(attempt.scenario) && attempt.sceneProbeStep<3
                                && !payload.get("humanCount").isJsonNull() && payload.get("humanCount").getAsInt()==java.util.List.of(1,2,1).get(attempt.sceneProbeStep)
                                && candidateStorage.containsKey(CoordinationMemory.CONTEXT_STATE))attempt.sceneProbeStep++;
                    }
                    var events=saved.getEventHistory().toList();
                    receipt.inputEventId=events.stream().filter(e -> Long.valueOf(position).equals(e.sourcePosition()))
                            .findFirst().orElseThrow().getId();
                    if (response!=null) {
                        var canonical=events.stream().filter(e -> e.sourcePosition()!=null && e.sourcePosition()>position
                                && Objects.equals(response.getType(),e.getType()) && Objects.equals(response.getPayload(),e.getPayload()))
                                .reduce((a,b)->b).orElseThrow();
                        receipt.responseEventId=canonical.getId(); receipt.responseType=canonical.getType();
                        receipt.responsePayload=canonical.getPayload();
                    }
                    receipt.status=StudyTurn.Status.COMMITTED; receipt.finishedAt=StudyTurn.now();
                    receipt.committedTurn=++attempt.turnVersion; attempt.pendingRequest=null; attempt.updatedAt=Instant.now();
                    recorder.turn(attempt,receipt,saved,position);
                    receipts.saveAndFlush(receipt); attempts.saveAndFlush(attempt);
                    return saved;
                })).orElseThrow(() -> new IllegalStateException("Study agent unavailable"));
        } catch (RuntimeException failure) {
            org.slf4j.LoggerFactory.getLogger(StudyTurns.class).warn("Study turn interrupted; requestId={}, category={}",
                    request.requestId(),failure.getClass().getSimpleName());
            // Atomic commit may already have succeeded even when a later transport/publication fails.
            // Read durable truth; never retry inference here.
            transaction.executeWithoutResult(tx -> {
                var attempt=attempts.lockById(claim.attemptId()).orElse(null);
                if(attempt==null)return; // An operator erased this session during inference.
                var receipt=receipts.findByAttemptIdAndRequestId(attempt.id,request.requestId()).orElseThrow();
                if (receipt.status==StudyTurn.Status.PENDING) {
                    receipt.status=attempt.closed()?StudyTurn.Status.REJECTED:StudyTurn.Status.UNCERTAIN;
                    receipt.reason=attempt.closed()?"attempt_closed":"execution_interrupted";
                    receipt.finishedAt=StudyTurn.now(); receipts.saveAndFlush(receipt);
                }
            });
        }
        return lookup(token,request.requestId());
    }
    public Conversation conversation(String token) {
        return transaction.execute(tx -> {
            var attempt=sessions.require(token,true);
            var entries=receipts.findByAttemptIdOrderByReceivedAt(attempt.id).stream()
                    .map(r -> new Entry(r.input,view(r))).toList();
            if (attempt.agentId==null) return new Conversation(attempt.turnVersion,entries,null,null,null,0);
            var storage=agentRepository.findStorageById(attempt.agentId).orElseThrow();
            try {
                JsonNode draft=storage.containsKey(CoordinationMemory.DRAFT)?json.readTree(storage.get(CoordinationMemory.DRAFT).toString()):null;
                JsonNode agreement=storage.containsKey(CoordinationMemory.AGREEMENT)?json.readTree(storage.get(CoordinationMemory.AGREEMENT).toString()):null;
                return new Conversation(attempt.turnVersion,entries,CoordinationMemory.stage(storage),draft,agreement,
                        Integer.parseInt(TaskMemory.text(storage,TaskMemory.ACTIONS,"0")));
            } catch (java.io.IOException invalid) { throw new IllegalStateException("Invalid persisted study agreement",invalid); }
        });
    }
    public View lookup(String token,UUID requestId) {
        return transaction.execute(tx -> {
            var attempt=sessions.require(token,true);
            var receipt=receipts.findByAttemptIdAndRequestId(attempt.id,requestId)
                    .orElseThrow(() -> failure(HttpStatus.NOT_FOUND,"Unknown study request"));
            reconcile(attempt,receipt); return view(receipt);
        });
    }
    /** Explicit participant reconciliation closes the old authority; it never replays its input. */
    public View cancel(String token,UUID requestId) {
        return transaction.execute(tx -> {
            var attempt=sessions.require(token,true); open(attempt);
            var existing=receipts.findByAttemptIdAndRequestId(attempt.id,requestId);
            if (existing.isEmpty()) {
                interaction(attempt);
                // A delayed original POST must not execute after the client discards
                // a request whose receipt has not reached this server yet.
                var cancelled=new StudyTurn(attempt,requestId,attempt.turnVersion,"",Instant.now());
                cancelled.status=StudyTurn.Status.REJECTED; cancelled.reason="cancelled_before_receipt"; cancelled.finishedAt=StudyTurn.now();
                receipts.saveAndFlush(cancelled);
                if (attempt.pendingRequest==null) { attempt.turnVersion++; attempts.saveAndFlush(attempt); }
                recorder.procedure(attempt,"cancel:"+requestId); return view(cancelled);
            }
            var receipt=existing.get();
            if (receipt.status==StudyTurn.Status.COMMITTED) return view(receipt);
            if (requestId.equals(attempt.pendingRequest)) {
                receipt.status=StudyTurn.Status.REJECTED; receipt.reason="participant_cancelled";
                receipt.finishedAt=StudyTurn.now(); attempt.pendingRequest=null; attempt.turnVersion++;
                attempts.saveAndFlush(attempt); receipts.saveAndFlush(receipt);
                recorder.procedure(attempt,"cancel:"+requestId);
            }
            return view(receipt);
        });
    }
    private void reconcile(StudyAttempt attempt,StudyTurn receipt) {
        if (receipt.status==StudyTurn.Status.PENDING && (attempt.closed() || !Instant.now().isBefore(receipt.deadline))) {
            receipt.status=attempt.closed()?StudyTurn.Status.REJECTED:StudyTurn.Status.UNCERTAIN;
            receipt.reason=attempt.closed()?"attempt_closed":"request_deadline_elapsed";
            receipt.finishedAt=StudyTurn.now(); receipts.saveAndFlush(receipt);
        }
    }
    private static void interaction(StudyAttempt attempt) {
        if (attempt.agentId==null || !Set.of(StudyAttempt.Stage.COORDINATION,StudyAttempt.Stage.REVISION,StudyAttempt.Stage.TRIAL).contains(attempt.stage))
            throw failure(HttpStatus.CONFLICT,"Complete the study preparation first");
    }
    static View view(StudyTurn r) {
        return new View(r.requestId,r.status,r.committedTurn,r.inputEventId,r.responseEventId,r.responseType,
                r.responsePayload,r.receivedAt,r.finishedAt,r.reason,r.inputType==null?Event.TYPE_USER_UTTERANCE:r.inputType,r.expectedTurn,r.sceneVersion,r.sceneSensitive,r.entryRoute,r.navigationId);
    }
}
