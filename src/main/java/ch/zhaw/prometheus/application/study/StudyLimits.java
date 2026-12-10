package ch.zhaw.prometheus.application.study;

import java.time.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Procedural resource bounds; reaching one does not assert task success or discard assessment access. */
@Component
public class StudyLimits {
    private final int turns,minutes;
    private final StudyTurnRepository receipts;
    public StudyLimits(@Value("${prometheus.study.max-turns:60}")int turns,@Value("${prometheus.study.interaction-minutes:30}")int minutes,StudyTurnRepository receipts){
        if(turns<1 || turns>100 || minutes<1 || minutes>120)throw new IllegalArgumentException("Invalid study interaction bounds");
        this.turns=turns;this.minutes=minutes;this.receipts=receipts;
    }
    public record Bounds(int maxTurns,int interactionMinutes){}
    public Bounds bounds(){return new Bounds(turns,minutes);}
    void checkCamera(StudyAttempt attempt){
        if(receipts.countByAttemptIdAndInputType(attempt.id,ch.zhaw.prometheus.agentdefs.study.StudyVision.EVENT)-attempt.explorationCameraBase>=400
                || expired(attempt))
            throw StudySessions.failure(HttpStatus.TOO_MANY_REQUESTS,"This interaction reached its study limit. Finish the interaction to save your assessments, or withdraw.");
    }
    void check(StudyAttempt attempt){
        if(receipts.countByAttemptId(attempt.id)-attempt.explorationReceiptBase-(StudySessions.camera(attempt)?receipts.countByAttemptIdAndInputType(attempt.id,ch.zhaw.prometheus.agentdefs.study.StudyVision.EVENT)-attempt.explorationCameraBase:0)>=turns || expired(attempt))
            throw StudySessions.failure(HttpStatus.TOO_MANY_REQUESTS,"This interaction reached its study limit. Finish the interaction to save your assessments, or withdraw.");
    }
    private boolean expired(StudyAttempt attempt){var start=attempt.explorationStartedAt==null?attempt.interactionStartedAt:attempt.explorationStartedAt;return start!=null&&!Instant.now().isBefore(start.plusSeconds(minutes*60L));}
}
