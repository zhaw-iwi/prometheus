package ch.zhaw.prometheus.application.study;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.*;
import com.google.gson.Gson;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ch.zhaw.prometheus.agentdefs.AgentCreationContext;
import ch.zhaw.prometheus.agentdefs.study.StudyCoordinationAgent;
import ch.zhaw.prometheus.application.AgentApplicationService;
import ch.zhaw.prometheus.model.policy.PromptMessageAssembler;
import ch.zhaw.prometheus.spi.LanguageModelGateway;
import static ch.zhaw.prometheus.application.study.StudyAttempt.*;

@Service
public class StudySessions {
    public static final String SYNTHETIC_CONSENT = "synthetic-test-v3";
    public static final String SYNTHETIC_INFORMATION="This is a synthetic software test, not research participation. Use invented information only. No microphone or audio is used. The optional camera sends derived observations only. Private survey answers are stored for testing and are not sent to the assistant.";
    public record View(UUID id, long version, Mode mode, String scenario, String materialsVersion,
            Stage stage, String consentVersion, Instant consentedAt, Instant createdAt, Instant updatedAt,
            UUID predecessorId, long turnVersion, UUID pendingRequest, String finishReason,UUID participantId,String allocationKind,Long allocationOrdinal,Instant interactionStartedAt,UUID cohortId,UUID primaryFreezeId,UUID postLockId,Instant postLockedAt,String challengePack,String rubricVersion,Instant explorationStartedAt,Instant explorationFinishedAt,boolean finalEvaluation,boolean compareFirst) {}
    public record Invitation(View session, String token) {
        @Override public String toString() { return "StudyInvitation[session="+session.id()+", credential=REDACTED]"; }
    }
    public record Page(View session,String title,String task,List<StudyMaterials.Item> fields,String information,
            String informationVersion,String formKind,String debrief,boolean camera,Instant serverTime,StudyMaterials.Workflow workflow,List<StudyMaterials.WorkflowStep> guide,String welcome,String brief,String start,String evaluation,String comparison) {}
    private final StudyAttemptRepository attempts;
    private final StudyFormRepository forms;
    private final StudyMaterials materials;
    private final StudyCoordinationAgent definition;
    private final AgentApplicationService agents;
    private final AgentCreationContext creation;
    private final boolean collectionEnabled;
    private final String collectionMode;
    private final String informationVersion;
    private final String informationText;
    private final StudyProtocol protocol;
    private final StudyAllocator allocator;
    private final Gson json = new Gson();
    private final StudyRecorder recorder;
    private final StudyTurnRepository receipts;
    private final StudyAgentRegistry ownership;
    private final StudyAdmission admission;
    public StudySessions(StudyAttemptRepository attempts, StudyFormRepository forms, StudyMaterials materials,
            StudyCoordinationAgent definition, AgentApplicationService agents, PromptMessageAssembler prompts,
            LanguageModelGateway gateway, @Value("${prometheus.study.collection-enabled:false}") boolean enabled,
            @Value("${prometheus.study.collection-mode:CLOSED}") String collectionMode,
            @Value("${prometheus.study.information-version:}") String informationVersion,
            @Value("${prometheus.study.information-text:}") String informationText,StudyProtocol protocol,StudyAllocator allocator,StudyRecorder recorder,StudyTurnRepository receipts,StudyAgentRegistry ownership,StudyAdmission admission) {
        this.attempts=attempts; this.forms=forms; this.materials=materials; this.definition=definition;
        this.agents=agents; creation=new AgentCreationContext(prompts,gateway);
        collectionEnabled=enabled; this.collectionMode=collectionMode; this.informationVersion=informationVersion;
        this.informationText=informationText;this.protocol=protocol;
        this.allocator=allocator;
        this.recorder=recorder;
        this.receipts=receipts;
        this.ownership=ownership;
        this.admission=admission;
    }
    @Transactional
    public Invitation invite(Mode mode, String scenario, UUID predecessor) {
        return issue(mode,scenario,predecessor,null,null);
    }
    public boolean invitationsOpen(Mode mode) {
        return mode == Mode.SYNTHETIC || (collectionEnabled && mode!=null && mode.name().equals(collectionMode) && admission.enabled()
                && !informationText.isBlank() && !informationVersion.isBlank()
                && materials.manifest().scenarios().stream().allMatch(StudyMaterials.Scenario::ready));
    }
    Invitation issue(Mode mode,String scenario,UUID predecessor,StudyCohort cohort,StudyAllocator.Assignment allocation) {
        if (mode==null) throw failure(HttpStatus.BAD_REQUEST,"Attempt mode is required");
        if (!invitationsOpen(mode)) throw failure(HttpStatus.CONFLICT,"Human collection is not open");
        UUID participant=UUID.randomUUID();
        UUID cohortId=cohort==null?null:cohort.id;
        var selected=materials.select(cohort==null?null:cohort.materialsVersion);
        if (predecessor!=null) {
            var membership=attempts.membership(predecessor).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown attempt"));
            attempts.lockRoot(membership.getParticipant()).orElseThrow(()->failure(HttpStatus.NOT_FOUND,"Unknown session"));
            var previous=attempts.lockById(predecessor).orElseThrow(() -> failure(HttpStatus.NOT_FOUND,"Unknown attempt"));
            if(scenario==null)scenario=previous.scenario;
            cohortId=previous.cohortId;
            selected=protocol.materials(previous);
            if (previous.stage==Stage.REPLACED) throw failure(HttpStatus.CONFLICT,"Attempt already replaced");
            if(previous.mode!=mode || !previous.scenario.equals(scenario))throw failure(HttpStatus.CONFLICT,"A replacement preserves participant mode and scenario");
            participant=previous.participantId==null?previous.id:previous.participantId;
            previous.advance(Stage.REPLACED);
            attempts.saveAndFlush(previous); recorder.procedure(previous,"replaced");
            release(previous);
        }
        if(scenario==null) {
            if(allocation==null)allocation=allocator.next(mode);
            scenario=allocation.scenario();
        } else if(mode!=Mode.SYNTHETIC && predecessor==null)throw failure(HttpStatus.BAD_REQUEST,"Human attempts use balanced random allocation");
        materials.scenario(scenario);
        byte[] secret=new byte[32]; new SecureRandom().nextBytes(secret);
        String token=Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        var attempt=new StudyAttempt(hash(token),mode,scenario,selected.version(),predecessor);
        attempt.cohortId=cohortId;
        attempt.challengePack=selected.challengePack();
        attempt.rubricVersion=selected.rubricVersion();
        attempt.participantId=participant;attempt.informationVersion=mode==Mode.SYNTHETIC?SYNTHETIC_CONSENT:informationVersion;
        attempt.allocationKind=predecessor!=null?"REPLACEMENT":cohortId!=null?"COHORT_BALANCED":allocation==null?"ASSIGNED_SYNTHETIC":"BALANCED_RANDOM";
        attempt.allocationOrdinal=allocation==null?null:allocation.ordinal();
        attempt.informationText=mode==Mode.SYNTHETIC?(camera(attempt)?"Synthetic camera software test: use invented information. Camera images are processed locally; only derived face/person/sign observations are transmitted and stored. No microphone is used. Private survey information is not shown to the assistant.":SYNTHETIC_INFORMATION):informationText;
        attempt=attempts.saveAndFlush(attempt);
        recorder.created(attempt,selected); recorder.procedure(attempt,"created");
        return new Invitation(view(attempt),token);
    }
    @Transactional(readOnly=true)
    public View get(String token) { return participantView(require(token,false)); }
    @Transactional
    public StudyAdmission.Status presence(String token){
        var attempt=require(token,true);open(attempt);
        if(Set.of(Stage.COORDINATION,Stage.REVISION,Stage.TRIAL).contains(attempt.stage))admission.acquire(attempt.id);
        return admission.status();
    }
    private void release(StudyAttempt attempt){admission.releaseAfterCommit(attempt.id);}
    @Transactional(readOnly=true)
    public View inspect(UUID id) { return view(attempts.findById(id).orElseThrow(() -> failure(HttpStatus.NOT_FOUND,"Unknown attempt"))); }
    @Transactional(readOnly=true)
    public Page page(String token) {
        return page(require(token,false));
    }
    private Page page(StudyAttempt attempt) {
        var frozen=protocol.materials(attempt);
        var scenario=frozen.scenarios().stream().filter(item -> item.id().equals(attempt.scenario)).findFirst().orElseThrow();
        var fields=switch(attempt.stage) {
            case PRE -> frozen.pre();
            case ASSESSMENT -> frozen.assessment();
            case POST -> frozen.post();
            default -> List.<StudyMaterials.Item>of();
        };
        boolean briefing=attempt.stage==Stage.BRIEFING;
        boolean show=briefing || attempt.agentId!=null && !attempt.closed();
        String kind=switch(attempt.stage){
            case PRE->"pre";case ASSESSMENT->"readiness";case POST->"post";default->null;
        };
        return new Page(participantView(attempt),scenario.title(),show?scenario.task():null,fields,
                attempt.informationText,attempt.informationVersion,kind,
                attempt.stage==Stage.COMPLETE?frozen.debrief():null,camera(attempt),Instant.now(),frozen.workflow(),
                show?scenario.guide():null,briefing?frozen.welcome():null,show?frozen.brief():null,
                show?frozen.start():null,frozen.evaluation(),frozen.comparison());
    }
    @Transactional
    public org.springframework.web.servlet.mvc.method.annotation.SseEmitter stream(String token,String cursor) {
        var attempt=require(token,true); open(attempt);
        if (attempt.agentId==null) throw failure(HttpStatus.CONFLICT,"Complete preparation first");
        if (cursor!=null && cursor.length()>64) throw failure(HttpStatus.BAD_REQUEST,"Invalid event cursor");
        var emitter=agents.subscribeBehaviour(attempt.agentId,cursor).orElseThrow(() -> failure(HttpStatus.NOT_FOUND,"Study conversation unavailable"));
        // Flush headers immediately even when the replay cursor is already current.
        try { emitter.send(org.springframework.web.servlet.mvc.method.annotation.SseEmitter.event().comment("connected")); }
        catch (java.io.IOException disconnected) { emitter.completeWithError(disconnected); }
        return emitter;
    }
    @Transactional
    public View finish(String token,String reason) {
        return view(finishInteraction(token,reason));
    }
    @Transactional
    public Page finishPage(String token,String reason) {
        return page(finishInteraction(token,reason));
    }
    private StudyAttempt finishInteraction(String token,String reason) {
        var attempt=require(token,true); open(attempt);
        if (reason==null || !Set.of("ACTIVITY_ENDED","NO_AGREEMENT","UNRESOLVED","TECHNICAL","TIMEOUT").contains(reason))
            throw failure(HttpStatus.BAD_REQUEST,"Choose an interaction outcome");
        if (Set.of(Stage.ASSESSMENT,Stage.POST).contains(attempt.stage)) {
            if(!reason.equals(attempt.finishReason))throw failure(HttpStatus.CONFLICT,"Interaction ending already recorded");return attempt;
        }
        if (!Set.of(Stage.COORDINATION,Stage.REVISION,Stage.TRIAL).contains(attempt.stage))
            throw failure(HttpStatus.CONFLICT,"Complete preparation first");
        if (attempt.pendingRequest!=null) {
            var receipt=receipts.findByAttemptIdAndRequestId(attempt.id,attempt.pendingRequest).orElseThrow();
            if (receipt.status!=StudyTurn.Status.COMMITTED) {
                receipt.status=StudyTurn.Status.REJECTED; receipt.reason="interaction_finished"; receipt.finishedAt=StudyTurn.now();
                receipts.saveAndFlush(receipt);
            }
            attempt.pendingRequest=null; attempt.turnVersion++;
        }
        if(attempt.postLockId!=null){
            attempt.explorationFinishedAt=StudyTurn.now();attempt.advance(Stage.COMPLETE);attempts.saveAndFlush(attempt);
            recorder.exploratoryAssessment(attempt);recorder.procedure(attempt,"exploratory-finish");release(attempt);return attempt;
        }
        attempt.finishReason=reason; attempt.advance(Stage.ASSESSMENT);
        attempts.saveAndFlush(attempt);recorder.procedure(attempt,"finish");recorder.assessment(attempt);release(attempt);return attempt;
    }
    void beginExploration(StudyAttempt attempt){
        if(attempt.explorationStartedAt!=null)throw failure(HttpStatus.CONFLICT,"The optional exploratory interaction has already been used");
        admission.acquire(attempt.id);attempt.explorationStartedAt=StudyTurn.now();attempt.explorationReceiptBase=receipts.countByAttemptId(attempt.id);
        attempt.explorationCameraBase=receipts.countByAttemptIdAndInputType(attempt.id,ch.zhaw.prometheus.agentdefs.study.StudyVision.EVENT);
        attempt.advance(Stage.COORDINATION);attempts.saveAndFlush(attempt);recorder.procedure(attempt,"exploratory-start");
    }
    @Transactional
    public View consent(String token,String version,boolean finalEvaluation,boolean compareFirst) {
        var attempt=require(token,true); open(attempt);
        if(!Objects.equals(attempt.informationVersion,version) || !finalEvaluation)
            throw failure(HttpStatus.BAD_REQUEST,"Confirm the current information and automatic final evaluation");
        if(attempt.consentedAt!=null) {
            if(attempt.compareFirst!=compareFirst || !attempt.finalEvaluation)
                throw failure(HttpStatus.CONFLICT,"Consent choices already recorded");
            return participantView(attempt);
        }
        stage(attempt,Stage.INFORMATION);
        attempt.consentVersion=version; attempt.consentedAt=StudyTurn.now();
        attempt.finalEvaluation=true;attempt.compareFirst=compareFirst;
        attempt.advance(Stage.PRE);
        attempts.saveAndFlush(attempt);recorder.procedure(attempt,"consent");
        return participantView(attempt);
    }
    @Transactional
    public View form(String token, String kind, Map<String,String> answers) {
        var attempt=require(token,true);
        Stage expected=switch(kind==null?"":kind) {
            case "pre" -> Stage.PRE;
            case "readiness" -> Stage.ASSESSMENT;case "post" -> Stage.POST;
            default -> throw failure(HttpStatus.BAD_REQUEST,"Unknown form");
        };
        if(Set.of(Stage.WITHDRAWN,Stage.REVOKED,Stage.REPLACED).contains(attempt.stage))
            throw failure(HttpStatus.CONFLICT,"This invitation is closed");
        validateForm(attempt,kind,answers);
        String encoded=json.toJson(new TreeMap<>(answers));
        var existing=forms.findByAttemptIdAndKind(attempt.id,kind);
        if (existing.isPresent()) {
            if (!existing.get().answers.equals(encoded)) throw failure(HttpStatus.CONFLICT,"Form already submitted");
            return view(attempt);
        }
        open(attempt);stage(attempt,expected);
        var form=forms.saveAndFlush(new StudyForm(attempt,kind,encoded));
        if(expected==Stage.ASSESSMENT) attempt.primaryFreezeId=recorder.freeze(attempt,form);
        if(expected==Stage.POST){
            if(attempt.primaryFreezeId==null)throw failure(HttpStatus.CONFLICT,"Complete the private readiness checkpoint first");
            attempt.postLockId=form.id;attempt.postLockedAt=form.createdAt;
        }
        attempt.advance(switch(expected){
            case PRE->Stage.BRIEFING;case ASSESSMENT->Stage.POST;case POST->Stage.COMPLETE;
            default->throw new IllegalStateException();
        });
        var result=saved(attempt);
        recorder.procedure(attempt,"form:"+kind);
        if (expected==Stage.POST) recorder.procedure(attempt,"complete");
        return result;
    }
    /** The launch is a distinct action. Reopening the brief does not create a form or a second agent. */
    @Transactional
    public View start(String token) {
        var attempt=require(token,true);open(attempt);
        if(attempt.agentId!=null)return view(attempt);
        stage(attempt,Stage.BRIEFING);
        admission.acquire(attempt.id);
        // This definition's starter is deterministic: no provider I/O in this transaction.
        // Agent and ownership binding commit together; no demo credential is issued.
        var guide = protocol.materials(attempt).workflow();
        var instance = guide == null ? definition.createInstance(creation) : definition.createInstance(creation, guide.opening());
        var agent=agents.persistCreatedAgent(instance);
        ((ch.zhaw.prometheus.model.task.TaskPolicy)agent.getCurrentState().ownPolicy()).storage().put(
                ch.zhaw.prometheus.agentdefs.study.StudyCoordinationUpdateAction.REQUIRED_ACTIVITY,new com.google.gson.JsonPrimitive(
                        "CARE_GAME"));
        ((ch.zhaw.prometheus.model.task.TaskPolicy)agent.getCurrentState().ownPolicy()).storage().put(
                ch.zhaw.prometheus.agentdefs.study.StudyVision.ENABLED,new com.google.gson.JsonPrimitive(camera(attempt)));
        ((ch.zhaw.prometheus.model.task.TaskPolicy)agent.getCurrentState().ownPolicy()).storage().put(
                ch.zhaw.prometheus.agentdefs.study.StudyCoordinationUpdateAction.LEVEL,new com.google.gson.JsonPrimitive(attempt.scenario));
        if(attempt.mode==Mode.SYNTHETIC)((ch.zhaw.prometheus.model.task.TaskPolicy)agent.getCurrentState().ownPolicy()).storage().put(
                ch.zhaw.prometheus.agentdefs.study.CareGame.CARD_OFFSET,new com.google.gson.JsonPrimitive(0));
        attempt.agentId=agent.getId();
        attempt.interactionStartedAt=StudyTurn.now();
        ownership.provision(agent.getId());
        attempt.advance(Stage.COORDINATION);
        attempts.saveAndFlush(attempt); recorder.provisioned(attempt,agent);
        recorder.procedure(attempt,"start");
        return view(attempt);
    }
    @Transactional
    public View withdraw(String token) {
        var attempt=require(token,true);
        if (attempt.stage==Stage.WITHDRAWN) return view(attempt);
        if(Set.of(Stage.REVOKED,Stage.REPLACED).contains(attempt.stage))open(attempt);
        attempt.advance(Stage.WITHDRAWN);
        var result=saved(attempt); recorder.procedure(attempt,"withdrawn");release(attempt); return result;
    }
    @Transactional
    public View revoke(UUID id) {
        var attempt=attempts.lockById(id).orElseThrow(() -> failure(HttpStatus.NOT_FOUND,"Unknown attempt"));
        if (Set.of(Stage.WITHDRAWN,Stage.REVOKED,Stage.REPLACED).contains(attempt.stage)) return view(attempt);
        attempt.advance(Stage.REVOKED);
        var result=saved(attempt); recorder.procedure(attempt,"revoked");release(attempt); return result;
    }
    StudyAttempt require(String token, boolean lock) {
        String digest=hash(token);
        return (lock?attempts.lockByHash(digest):attempts.findByTokenHash(digest))
                .orElseThrow(() -> failure(HttpStatus.UNAUTHORIZED,"Invalid study credential"));
    }
    static boolean camera(StudyAttempt attempt){return StudyMaterials.VERSION.equals(attempt.materialsVersion);}
    static void open(StudyAttempt attempt) {
        if (attempt.closed()) throw failure(HttpStatus.CONFLICT,"Attempt is closed");
    }
    static void stage(StudyAttempt attempt, Stage expected) {
        if (attempt.stage!=expected) throw failure(HttpStatus.CONFLICT,"Complete the current study step first");
    }
    private void validateForm(StudyAttempt attempt,String kind, Map<String,String> answers) {
        var frozen=protocol.materials(attempt);
        var items=switch(kind){
            case "pre"->frozen.pre();case "post"->frozen.post();case "readiness"->frozen.assessment();
            default->throw failure(HttpStatus.BAD_REQUEST,"Unknown form");
        };
        if(answers==null || !answers.keySet().equals(new HashSet<>(items.stream().map(StudyMaterials.Item::id).toList())))
            throw failure(HttpStatus.BAD_REQUEST,"Use the current form fields");
        for(var item:items){String value=answers.get(item.id());
            if(value==null || value.length()>2000 || !item.optional()&&value.isBlank())throw failure(HttpStatus.BAD_REQUEST,"Complete required fields (maximum 2000 characters each)");
            if(item.kind().equals("rating7") && !value.matches("[1-7]") && !"SKIP".equals(value)
                    && !("NOT_APPLICABLE".equals(value) && Set.of("A","G","E").contains(item.section())))
                throw failure(HttpStatus.BAD_REQUEST,"Choose a rating or explicit missing response");
            if(item.kind().equals("choice") && !item.choices().contains(value))throw failure(HttpStatus.BAD_REQUEST,"Choose a listed response");
        }
    }
    View saved(StudyAttempt attempt) { return view(attempts.saveAndFlush(attempt)); }
    private static View participantView(StudyAttempt a) {
        return view(a,a.stage==Stage.INFORMATION || a.stage==Stage.PRE);
    }
    static View view(StudyAttempt a) {return view(a,false);}
    private static View view(StudyAttempt a,boolean concealed) {
        return new View(a.id,a.version,a.mode,concealed?null:a.scenario,a.materialsVersion,a.stage,a.consentVersion,a.consentedAt,
                a.createdAt,a.updatedAt,a.predecessorId,a.turnVersion,a.pendingRequest,a.finishReason,a.participantId==null?a.id:a.participantId,a.allocationKind,a.allocationOrdinal,a.interactionStartedAt,a.cohortId,a.primaryFreezeId,a.postLockId,a.postLockedAt,a.challengePack,a.rubricVersion,a.explorationStartedAt,a.explorationFinishedAt,a.finalEvaluation,a.compareFirst);
    }
    static String hash(String token) {
        if (token==null || !token.matches("[A-Za-z0-9_-]{43}")) throw failure(HttpStatus.UNAUTHORIZED,"Invalid study credential");
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
    static ResponseStatusException failure(HttpStatus status,String message) { return new ResponseStatusException(status,message); }
}
