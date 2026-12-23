package ch.zhaw.prometheus.application.study;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

/** Procedural research state; never an agent prompt or task state. */
@Entity
@Table(name = "study_attempt", indexes={@Index(name="ix_study_attempt_cohort",columnList="cohort_id"),@Index(name="ix_study_attempt_participant",columnList="participant_id")})
public class StudyAttempt {
    public enum Mode { SYNTHETIC, PILOT, MAIN }
    public enum Stage { INFORMATION, PRE, BRIEFING, COORDINATION, REVISION, TRIAL, ASSESSMENT, POST,
        COMPLETE, WITHDRAWN, REVOKED, REPLACED }
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable=false, unique=true, length=64) String tokenHash;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=16) Mode mode;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=24) Stage stage;
    @Column(nullable=false, length=24) String scenario;
    @Column(nullable=false, length=64) String materialsVersion;
    @Column(length=100) String consentVersion;
    Instant consentedAt;
    boolean finalEvaluation;
    boolean compareFirst;
    Instant interactionStartedAt;
    Instant explorationStartedAt;
    Instant explorationFinishedAt;
    long explorationReceiptBase;
    long explorationCameraBase;
    @Column(nullable=false) Instant createdAt;
    @Column(nullable=false) Instant updatedAt;
    UUID primaryFreezeId;
    UUID postLockId;
    Instant postLockedAt;
    @Column(nullable=false,length=64) String challengePack=StudyMaterials.CHALLENGE_PACK;
    @Column(nullable=false,length=64) String rubricVersion=StudyMaterials.RUBRIC;
    UUID predecessorId;
    UUID participantId;
    @Column(name="cohort_id") UUID cohortId;
    @Column(length=32) String allocationKind;
    Long allocationOrdinal;
    @Column(length=100) String informationVersion;
    @Column(columnDefinition="text") String informationText;
    @Column(unique=true) UUID agentId;
    long turnVersion;
    UUID pendingRequest;
    long sceneVersion;
    @Column(columnDefinition="text") String scenePayload;
    @Column(length=24) String finishReason;
    protected StudyAttempt() {}
    StudyAttempt(String tokenHash, Mode mode, String scenario, String materialsVersion, UUID predecessorId) {
        this.tokenHash=tokenHash; this.mode=mode; this.scenario=scenario;
        this.materialsVersion=materialsVersion; this.predecessorId=predecessorId;
        stage=Stage.INFORMATION; createdAt=updatedAt=StudyTurn.now();
    }
    boolean closed() { return switch(stage) {
        case COMPLETE, WITHDRAWN, REVOKED, REPLACED -> true; default -> false;
    }; }
    void advance(Stage next) { stage=next; updatedAt=StudyTurn.now(); }
}
