package ch.zhaw.prometheus.application.study;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

/** Immutable submitted configuration; execution status lives on its independent cases. */
@Entity
@Table(name="study_arena_entry",uniqueConstraints={@UniqueConstraint(columnNames={"attempt_id","request_id"}),@UniqueConstraint(columnNames={"attempt_id","ordinal"})})
public class StudyArenaEntry {
    @Id UUID id;
    @Column(name="attempt_id",nullable=false) UUID attemptId;
    @Column(name="request_id",nullable=false) UUID requestId;
    @Column(nullable=false) int ordinal;
    UUID predecessorId;
    @Column(nullable=false) UUID primaryFreezeId;
    @Column(nullable=false) UUID postLockId;
    @Column(nullable=false) UUID acceptanceId;
    @Column(nullable=false) long revision;
    @Column(nullable=false,length=8) String level;
    @Column(nullable=false,length=64) String challengePack;
    @Column(nullable=false,length=64) String rubricVersion;
    @Column(nullable=false,columnDefinition="text") String specification;
    @Column(nullable=false,columnDefinition="text") String settings;
    @Column(nullable=false,length=64) String settingsHash;
    @Column(nullable=false) Instant createdAt;
    @Column(nullable=false) Instant postLockedAt;
    protected StudyArenaEntry(){}
}
