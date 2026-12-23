package ch.zhaw.prometheus.application.study;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import static ch.zhaw.prometheus.application.study.StudySessions.failure;

/** Evaluation and viewing require the original final consent and the completed post lock. */
@Service
public class StudyArenaAccess {
    public record Eligibility(boolean eligible,UUID primaryFreezeId,UUID postLockId,String level,String challengePack,String rubricVersion,long revision,boolean newerDraft,com.fasterxml.jackson.databind.JsonNode specification) {}
    private final StudySessions sessions;
    private final StudyRecordRepository records;
    private final StudyRecorder recorder;
    public StudyArenaAccess(StudySessions sessions,StudyRecordRepository records,StudyRecorder recorder){
        this.sessions=sessions;this.records=records;this.recorder=recorder;
    }
    @Transactional(readOnly=true)
    public Eligibility eligibility(String token){
        var attempt=sessions.require(token,false);requireLocked(attempt);
        var freeze=records.findByAttemptIdAndRecordKey(attempt.id,"primary-freeze").orElseThrow();
        var configuration=recorder.parse(freeze.payload).path("configuration");
        boolean accepted=configuration.hasNonNull("accepted");
        return new Eligibility(accepted,attempt.primaryFreezeId,attempt.postLockId,attempt.scenario,attempt.challengePack,attempt.rubricVersion,
            configuration.at("/accepted/revision").asLong(),configuration.path("newerDraft").asBoolean(),configuration.at("/accepted/agreement"));
    }
    static void requireLocked(StudyAttempt attempt){
        if(!attempt.finalEvaluation || attempt.stage!=StudyAttempt.Stage.COMPLETE || attempt.primaryFreezeId==null || attempt.postLockId==null)
            throw failure(HttpStatus.CONFLICT,"Complete and lock the private questionnaire before arena access");
    }
}
