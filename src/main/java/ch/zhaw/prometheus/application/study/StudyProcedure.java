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
            String vision,long sceneVersion,String signScope,StudyWorkflow workflow) {}
    private final StudySessions sessions;
    private final StudyFormRepository forms;
    private final AgentRepository agents;
    private final StudyRecorder recorder;
    public StudyProcedure(StudySessions sessions,StudyFormRepository forms,AgentRepository agents,StudyRecorder recorder) {
        this.sessions=sessions;this.forms=forms;this.agents=agents;this.recorder=recorder;
    }
    Storage storage(StudyAttempt attempt) { return agents.findStorageById(attempt.agentId).orElseThrow(); }
    static String revision(Storage storage) { return TaskMemory.text(storage,TaskMemory.REVISION,"0"); }
    boolean required(Storage storage) { var draft=CoordinationMemory.agreement(storage,CoordinationMemory.DRAFT);return CoordinationMemory.ready(storage) && draft.activity()!=null; }
    boolean saved(StudyAttempt attempt,Storage storage) { return forms.findByAttemptIdAndKind(attempt.id,"prediction."+revision(storage)).isPresent(); }
    @Transactional(readOnly=true)
    public Activity view(String token) {
        var attempt=sessions.require(token,false); open(attempt);
        if(attempt.agentId==null) return new Activity("0",false,false,null,null,0,null,null);
        var storage=storage(attempt);
        boolean reviewing=attempt.postLockId==null && Set.of(StudyAttempt.Stage.COORDINATION,
                StudyAttempt.Stage.REVISION,StudyAttempt.Stage.TRIAL).contains(attempt.stage);
        return new Activity(revision(storage),reviewing&&required(storage),saved(attempt,storage),text(ch.zhaw.prometheus.agentdefs.study.CareGame.publicState(storage)),
                attempt.scenePayload,attempt.sceneVersion,text(ch.zhaw.prometheus.agentdefs.study.StudySigns.scope(storage)),
                StudyWorkflow.read(storage,attempt.pendingRequest!=null));
    }
    private static String text(JsonObject value){return value==null?null:value.toString();}
    @Transactional
    public Activity predict(String token,Map<String,String> answer) {
        var attempt=sessions.require(token,true); open(attempt);
        if(attempt.postLockId!=null)throw failure(HttpStatus.CONFLICT,"No further private questionnaire follows arena feedback");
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
        var storage=storage(attempt); return attempt.postLockId!=null || !required(storage) || saved(attempt,storage);
    }
    void validateSign(StudyAttempt attempt,JsonObject payload) {
        String rejected=ch.zhaw.prometheus.agentdefs.study.StudySigns.rejection(storage(attempt),payload,java.time.Instant.now());
        if(rejected!=null)throw new StudySubmissionConflict(StudySubmissionConflict.Reason.SIGN_SCOPE);
    }
}
