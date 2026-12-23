package ch.zhaw.prometheus.application.study;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.google.gson.*;
import ch.zhaw.prometheus.model.Storage;
import ch.zhaw.prometheus.model.task.*;
import ch.zhaw.prometheus.repositories.AgentRepository;
import static ch.zhaw.prometheus.application.study.StudySessions.*;

/** Read the current activity without exposing private questionnaire state. */
@Service
public class StudyProcedure {
    public record Activity(String revision,String game,
            String vision,long sceneVersion,String signScope,StudyWorkflow workflow) {}
    private final StudySessions sessions;
    private final AgentRepository agents;
    public StudyProcedure(StudySessions sessions,AgentRepository agents) {
        this.sessions=sessions;this.agents=agents;
    }
    Storage storage(StudyAttempt attempt) { return agents.findStorageById(attempt.agentId).orElseThrow(); }
    static String revision(Storage storage) { return TaskMemory.text(storage,TaskMemory.REVISION,"0"); }
    @Transactional(readOnly=true)
    public Activity view(String token) {
        var attempt=sessions.require(token,false); open(attempt);
        if(attempt.agentId==null) return new Activity("0",null,null,0,null,null);
        var storage=storage(attempt);
        return new Activity(revision(storage),text(ch.zhaw.prometheus.agentdefs.study.CareGame.publicState(storage)),
                attempt.scenePayload,attempt.sceneVersion,text(ch.zhaw.prometheus.agentdefs.study.StudySigns.scope(storage)),
                StudyWorkflow.read(storage,attempt.pendingRequest!=null));
    }
    private static String text(JsonObject value){return value==null?null:value.toString();}
    void validateSign(StudyAttempt attempt,JsonObject payload) {
        String rejected=ch.zhaw.prometheus.agentdefs.study.StudySigns.rejection(storage(attempt),payload,java.time.Instant.now());
        if(rejected!=null)throw new StudySubmissionConflict(StudySubmissionConflict.Reason.SIGN_SCOPE);
    }
}
