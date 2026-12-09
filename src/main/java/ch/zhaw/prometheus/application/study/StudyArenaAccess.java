package ch.zhaw.prometheus.application.study;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import static ch.zhaw.prometheus.application.study.StudySessions.failure;

/** All optional arena operations share this authority check; completion and withdrawal are distinct. */
@Service
public class StudyArenaAccess {
    public record Eligibility(boolean eligible,UUID primaryFreezeId,UUID postLockId,String level,String challengePack,String rubricVersion) {}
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
        boolean accepted=recorder.parse(freeze.payload).path("configuration").hasNonNull("accepted");
        return new Eligibility(accepted,attempt.primaryFreezeId,attempt.postLockId,attempt.scenario,attempt.challengePack,attempt.rubricVersion);
    }
    static void requireLocked(StudyAttempt attempt){
        if(attempt.stage!=StudyAttempt.Stage.COMPLETE || attempt.primaryFreezeId==null || attempt.postLockId==null)
            throw failure(HttpStatus.CONFLICT,"Complete and lock the private questionnaire before arena access");
    }
}
