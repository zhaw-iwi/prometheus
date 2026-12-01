package ch.zhaw.prometheus.application.study;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

/** Idempotent operator provisioning; only attempt IDs are retained, never invitation secrets. */
@Entity @Table(name="study_batch",indexes=@Index(name="ix_study_batch_cohort",columnList="cohort_id"))
public class StudyBatch {
    @Id UUID id;
    @Version long version;
    @Enumerated(EnumType.STRING) @Column(length=16) StudyAttempt.Mode mode;
    int requested;
    @Column(name="cohort_id") UUID cohortId;
    @Column(columnDefinition="text") String attemptIds;
    Instant createdAt;
    protected StudyBatch(){}
}
