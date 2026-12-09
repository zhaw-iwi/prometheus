package ch.zhaw.prometheus.application.study;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name="study_arena_case",uniqueConstraints=@UniqueConstraint(columnNames={"entry_id","encounter","case_name","run_number"}))
public class StudyArenaCase {
    public enum Status { READY, PENDING, AWAITING_DELIVERY, COMPLETE, INTERRUPTED }
    @Id UUID id;
    @Column(name="entry_id",nullable=false) UUID entryId;
    @Column(nullable=false,length=32) String encounter;
    @Column(name="case_name",nullable=false,length=16) String caseName;
    @Column(name="run_number",nullable=false) int runNumber;
    UUID rerunOf;
    UUID rerunRequest;
    @Column(nullable=false,unique=true) UUID agentId;
    @Column(nullable=false) int seed;
    @Column(nullable=false) int nextStep;
    @Column(nullable=false,columnDefinition="text") String resident;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) Status status;
    @Column(nullable=false) Instant createdAt;
    Instant finishedAt;
    @Column(length=80) String reason;
    protected StudyArenaCase(){}
}
