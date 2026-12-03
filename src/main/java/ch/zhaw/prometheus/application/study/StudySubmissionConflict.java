package ch.zhaw.prometheus.application.study;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Only thrown before a receipt is claimed. Codes and messages never contain participant input. */
public final class StudySubmissionConflict extends ResponseStatusException {
    public enum Reason {
        STALE_TURN("The conversation changed before delivery. Review the latest reply, then send your saved message."),
        STALE_CAMERA("The camera needs a fresh observation. Check the preview or start the camera, then send your saved message."),
        PREDICTION_REQUIRED("Save your private prediction before accepting the proposal, then send your message."),
        PENDING_REQUEST("Another submission is pending. Check its saved result, then send your draft."),
        SIGN_SCOPE("That sign could not be applied to this question. Lower your hand and show a fresh sign for the displayed question.");
        final String message;
        Reason(String message){this.message=message;}
    }
    public final Reason reason;
    public StudySubmissionConflict(Reason reason){super(HttpStatus.CONFLICT,reason.message);this.reason=reason;}
}
