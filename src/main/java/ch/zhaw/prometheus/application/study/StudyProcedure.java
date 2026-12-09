package ch.zhaw.prometheus.application.study;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import com.google.gson.*;
import ch.zhaw.prometheus.model.Storage;
import ch.zhaw.prometheus.model.coordination.*;
import ch.zhaw.prometheus.model.task.*;
import ch.zhaw.prometheus.repositories.AgentRepository;
import static ch.zhaw.prometheus.application.study.StudySessions.*;

/** Private predictions gate the procedure; they never supply an agent instruction or answer. */
@Service
public class StudyProcedure {
    public record Activity(String revision,boolean predictionRequired,boolean predictionSaved,String game,
            String revisionInstruction,String probeInstruction,String context,String scene,long sceneVersion,boolean sceneApplied,int sceneProbeStep,List<Integer> sceneProbe,
            String signs,String signScope,com.fasterxml.jackson.databind.JsonNode guideProgress,StudyWorkflow workflow) {}
    private final StudySessions sessions;
    private final StudyFormRepository forms;
    private final AgentRepository agents;
    private final StudyRecorder recorder;
    private final StudyRecordRepository records;
    private final StudyProtocol protocol;
    public StudyProcedure(StudySessions sessions,StudyFormRepository forms,AgentRepository agents,StudyRecorder recorder,StudyRecordRepository records,StudyProtocol protocol) {
        this.sessions=sessions;this.forms=forms;this.agents=agents;this.recorder=recorder;this.records=records;
        this.protocol=protocol;
    }
    Storage storage(StudyAttempt attempt) { return agents.findStorageById(attempt.agentId).orElseThrow(); }
    static String revision(Storage storage) { return TaskMemory.text(storage,TaskMemory.REVISION,"0"); }
    boolean required(Storage storage) { var draft=CoordinationMemory.agreement(storage,CoordinationMemory.DRAFT);return CoordinationMemory.ready(storage) && draft.activity()!=null; }
    boolean saved(StudyAttempt attempt,Storage storage) { return forms.findByAttemptIdAndKind(attempt.id,"prediction."+revision(storage)).isPresent(); }
    @Transactional(readOnly=true)
    public Activity view(String token) {
        var attempt=sessions.require(token,false); open(attempt);
        if(attempt.agentId==null) return new Activity("0",false,false,null,null,null,null,null,0,true,0,List.of(),null,null,null,null);
        var storage=storage(attempt);
        return new Activity(revision(storage),required(storage),saved(attempt,storage),text(ch.zhaw.prometheus.agentdefs.study.CareGame.publicState(storage)),null,null,null,
                attempt.scenePayload,attempt.sceneVersion,sceneApplied(attempt),0,List.of(),null,null,null,
                StudyWorkflow.read(attempt.scenario,storage,sceneApplied(attempt),attempt.pendingRequest!=null));
    }
    private static String text(JsonObject value){return value==null?null:value.toString();}
    @Transactional
    public Activity predict(String token,Map<String,String> answer) {
        var attempt=sessions.require(token,true); open(attempt);
        if (attempt.agentId==null || attempt.pendingRequest!=null || !Set.of(StudyAttempt.Stage.COORDINATION,StudyAttempt.Stage.REVISION,StudyAttempt.Stage.TRIAL).contains(attempt.stage))
            throw failure(HttpStatus.CONFLICT,"No reviewable proposal");
        var storage=storage(attempt);
        if (answer==null || !answer.keySet().equals(Set.of("revision","prediction")) || answer.get("prediction")==null
                || answer.get("prediction").isBlank() || answer.get("prediction").length()>2000) throw failure(HttpStatus.BAD_REQUEST,"Enter a prediction");
        if (!required(storage) || !revision(storage).equals(answer.get("revision"))) throw failure(HttpStatus.CONFLICT,"Review the current proposal");
        String kind="prediction."+revision(storage), encoded=new Gson().toJson(new TreeMap<>(answer));
        var existing=forms.findByAttemptIdAndKind(attempt.id,kind);
        if(existing.isPresent()) {
            if(!existing.get().answers.equals(encoded)) throw failure(HttpStatus.CONFLICT,"Prediction already submitted");
        } else {
            forms.saveAndFlush(new StudyForm(attempt,kind,encoded)); recorder.procedure(attempt,"form:"+kind);
        }
        return view(token);
    }
    boolean permitsStart(StudyAttempt attempt) {
        var storage=storage(attempt); return !required(storage) || saved(attempt,storage);
    }
    boolean sceneApplied(StudyAttempt attempt) {
        if(attempt.sceneVersion==0)return true;
        var scene=ch.zhaw.prometheus.agentdefs.study.StudyContext.scene(storage(attempt));
        return scene!=null && scene.get("sequence").getAsLong()==attempt.sceneVersion;
    }
    void validateSceneProbe(StudyAttempt attempt,JsonObject payload) {
        if(payload.has("probeStep"))throw failure(HttpStatus.BAD_REQUEST,"This protocol has no assigned scene probe");
    }
    void validateSign(StudyAttempt attempt,JsonObject payload) {
        if("L1".equals(attempt.scenario))throw failure(HttpStatus.CONFLICT,"This task has no sign simulation");
        String rejected=ch.zhaw.prometheus.agentdefs.study.StudySigns.rejection(storage(attempt),payload,java.time.Instant.now());
        if(rejected!=null)throw new StudySubmissionConflict(StudySubmissionConflict.Reason.SIGN_SCOPE);
    }
}
