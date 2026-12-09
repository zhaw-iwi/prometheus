package ch.zhaw.prometheus.application.study;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name="study_arena_step",uniqueConstraints=@UniqueConstraint(columnNames={"case_id","step_number"}))
public class StudyArenaStep {
    public enum Status { PENDING, COMMITTED, REPORTED, UNCERTAIN }
    @Id UUID id;
    @Column(name="case_id",nullable=false) UUID caseId;
    @Column(name="step_number",nullable=false) int stepNumber;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) Status status;
    @Column(nullable=false,columnDefinition="text") String action;
    @Column(nullable=false,length=80) String inputType;
    @Column(nullable=false,columnDefinition="text") String inputPayload;
    @Column(nullable=false,columnDefinition="text") String gameBefore;
    @Column(columnDefinition="text") String gameAfter;
    UUID inputEventId;
    UUID responseEventId;
    @Column(columnDefinition="text") String responsePayload;
    @Column(nullable=false) Instant requestedAt;
    @Column(nullable=false) Instant deadline;
    Instant committedAt;
    UUID renderOwner;
    Instant renderStartedAt;
    @Column(columnDefinition="text") String delivery;
    Instant deliveredAt;
    @Column(length=80) String reason;
    protected StudyArenaStep(){}
}
