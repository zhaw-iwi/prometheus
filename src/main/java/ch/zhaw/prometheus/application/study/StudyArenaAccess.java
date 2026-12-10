package ch.zhaw.prometheus.application.study;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import static ch.zhaw.prometheus.application.study.StudySessions.failure;

/** All optional arena operations share this authority check; completion and withdrawal are distinct. */
@Service
public class StudyArenaAccess {
    public record Eligibility(boolean eligible,UUID primaryFreezeId,UUID postLockId,String level,String challengePack,String rubricVersion,long revision,boolean newerDraft,com.fasterxml.jackson.databind.JsonNode specification,boolean canSubmit,boolean explorationStarted,boolean explorationFinished) {}
    private final StudySessions sessions;
    private final StudyRecordRepository records;
    private final StudyRecorder recorder;
    private final StudyArenaEntryRepository entries;
    public StudyArenaAccess(StudySessions sessions,StudyRecordRepository records,StudyRecorder recorder,StudyArenaEntryRepository entries){
        this.sessions=sessions;this.records=records;this.recorder=recorder;this.entries=entries;
    }
    @Transactional(readOnly=true)
    public Eligibility eligibility(String token){
        var attempt=sessions.require(token,false);requireLocked(attempt);
        var freeze=records.findByAttemptIdAndRecordKey(attempt.id,"primary-freeze").orElseThrow();
        var configuration=attempt.explorationFinishedAt==null?recorder.parse(freeze.payload).path("configuration"):recorder.parse(records.findByAttemptIdAndRecordKey(attempt.id,"exploratory-final").orElseThrow().payload);
        boolean accepted=configuration.hasNonNull("accepted");var submitted=entries.findByAttemptIdOrderByOrdinal(attempt.id);
        boolean canSubmit=accepted&&(submitted.isEmpty()||submitted.size()==1&&attempt.explorationFinishedAt!=null&&!configuration.path("acceptanceId").asText().equals(submitted.getFirst().acceptanceId.toString()));
        return new Eligibility(accepted,attempt.primaryFreezeId,attempt.postLockId,attempt.scenario,attempt.challengePack,attempt.rubricVersion,
            configuration.at("/accepted/revision").asLong(),configuration.path("newerDraft").asBoolean(),configuration.at("/accepted/agreement"),canSubmit,attempt.explorationStartedAt!=null,attempt.explorationFinishedAt!=null);
    }
    static void requireLocked(StudyAttempt attempt){
        if(attempt.stage!=StudyAttempt.Stage.COMPLETE || attempt.primaryFreezeId==null || attempt.postLockId==null)
            throw failure(HttpStatus.CONFLICT,"Complete and lock the private questionnaire before arena access");
    }
}
