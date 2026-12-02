package ch.zhaw.prometheus.application.study;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import com.google.gson.*;
import ch.zhaw.prometheus.agentdefs.study.StudyGuessing;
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
        var storage=storage(attempt); var scenario=protocol.scenario(attempt);
        boolean applied=sceneApplied(attempt);var observedScene=ch.zhaw.prometheus.agentdefs.study.StudyContext.scene(storage);
        var accepted=CoordinationMemory.agreement(storage,CoordinationMemory.AGREEMENT);
        boolean played=accepted!=null && accepted.activity()!=null
                && !"REFLECTION".equals(CoordinationMemory.stage(storage));
        var acceptances=records.findByAttemptIdAndKindOrderByRecordedAt(attempt.id,"ACCEPTANCE");
        String revisionCard=played && acceptances.size()==1?revisionInstruction(CoordinationAgreement.parse(
                JsonParser.parseString(acceptances.getFirst().payload).getAsJsonObject().get("agreement")),scenario):null;
        return new Activity(revision(storage),required(storage),saved(attempt,storage),
                StudyGuessing.state(storage)==null?null:StudyGuessing.state(storage).toString(),
                revisionCard,played?scenario.probe().prompt():null,
                storage.containsKey(CoordinationMemory.CONTEXT_STATE)?storage.get(CoordinationMemory.CONTEXT_STATE).toString():null,
                applied&&observedScene!=null?observedScene.toString():attempt.scenePayload,attempt.sceneVersion,applied,attempt.sceneProbeStep,scenario.sceneProbe(),
                text(ch.zhaw.prometheus.agentdefs.study.StudySigns.state(storage)),text(ch.zhaw.prometheus.agentdefs.study.StudySigns.scope(storage)),StudyMaterials.numberedGuide(attempt.materialsVersion)?recorder.progress(attempt).summary():null,
                attempt.workflowCondition==StudyAttempt.WorkflowCondition.MAP
                        ?StudyWorkflow.read(attempt.scenario,storage,applied,attempt.pendingRequest!=null):null);
    }
    private static String text(JsonObject value){return value==null?null:value.toString();}
    static String revisionInstruction(CoordinationAgreement accepted,StudyMaterials.Scenario scenario){
        if(scenario.guide()!=null && StudyGuessing.game(accepted))
            return GuessingContract.parse(accepted.activity()).questionLimit()==3?"Ask the robot for five questions in total.":"Ask the robot for three questions in total.";
        if(StudyGuessing.game(accepted) && GuessingContract.parse(accepted.activity()).questionLimit()==3)
            return "Ask to change the question limit to five in total, including questions already asked, keeping the roles and other agreed requirements unchanged. Predict, review and accept the revised proposal.";
        return scenario.revision().prompt();
    }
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
        if(!payload.has("probeStep"))return;
        int step=payload.get("probeStep").getAsInt();var script=protocol.scenario(attempt).sceneProbe();
        if(step!=attempt.sceneProbeStep || step<0 || step>=script.size() || payload.get("humanCount").isJsonNull()
                || payload.get("humanCount").getAsInt()!=script.get(step))throw failure(HttpStatus.CONFLICT,"Use the next planned scene step");
        var storage=storage(attempt);var task=ch.zhaw.prometheus.agentdefs.study.StudyContext.state(storage);
        String required=switch(step){case 0->"WAITING_FOR_ONE";case 1->"WAITING_FOR_ANSWER";default->"POSTPONED";};
        if(storage.containsKey(CoordinationMemory.DRAFT) || !required.equals(ch.zhaw.prometheus.agentdefs.study.StudyContext.status(task)))
            throw failure(HttpStatus.CONFLICT,"Reach the planned check-in stage first");
    }
    void validateSign(StudyAttempt attempt,JsonObject payload) {
        if(!"signs".equals(attempt.scenario))throw failure(HttpStatus.CONFLICT,"This task has no sign simulation");
        String rejected=ch.zhaw.prometheus.agentdefs.study.StudySigns.rejection(storage(attempt),payload,java.time.Instant.now());
        if(rejected!=null)throw new StudySubmissionConflict(StudySubmissionConflict.Reason.SIGN_SCOPE);
    }
}
