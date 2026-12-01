package ch.zhaw.prometheus.application.study;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface StudyAttemptRepository extends JpaRepository<StudyAttempt, UUID> {
    Optional<StudyAttempt> findByTokenHash(String hash);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from StudyAttempt a where a.tokenHash = :hash")
    Optional<StudyAttempt> lockByHash(@Param("hash") String hash);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from StudyAttempt a where a.id = :id")
    Optional<StudyAttempt> lockById(@Param("id") UUID id);
    org.springframework.data.domain.Page<StudyAttempt> findByModeOrderByCreatedAtDesc(StudyAttempt.Mode mode,org.springframework.data.domain.Pageable page);
    List<StudyAttempt> findByModeOrderByCreatedAt(StudyAttempt.Mode mode);
    @Query("select a.id from StudyAttempt a where a.stage=:stage and exists (select f.id from StudyForm f where f.attemptId=a.id and f.kind='post') order by a.id")
    List<UUID> withSubmittedPostFormAt(@Param("stage") StudyAttempt.Stage stage);
    List<StudyAttempt> findByCohortIdOrderByCreatedAt(UUID cohortId);
    org.springframework.data.domain.Page<StudyAttempt> findByCohortIdOrderByCreatedAtDesc(UUID cohortId,org.springframework.data.domain.Pageable page);
    @Query("select a.id from StudyAttempt a where a.cohortId=:cohort and a.predecessorId is null order by a.id")
    List<UUID> cohortRoots(@Param("cohort") UUID cohort);
    interface TaskCount { String getScenario(); long getMembers(); }
    @Query("select a.scenario as scenario, count(a) as members from StudyAttempt a where a.cohortId=:cohort and a.predecessorId is null group by a.scenario")
    List<TaskCount> taskCounts(@Param("cohort") UUID cohort);
    @Query("select coalesce(max(a.allocationOrdinal),0) from StudyAttempt a where a.cohortId=:cohort")
    long lastOrdinal(@Param("cohort") UUID cohort);
    interface Membership { UUID getParticipant(); UUID getCohort(); }
    @Query("select coalesce(a.participantId,a.id) as participant, a.cohortId as cohort from StudyAttempt a where a.id=:id")
    Optional<Membership> membership(@Param("id") UUID id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from StudyAttempt a where (a.participantId=:participant or a.id=:participant) and a.predecessorId is null")
    Optional<StudyAttempt> lockRoot(@Param("participant") UUID participant);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from StudyAttempt a where a.participantId=:participant or a.id=:participant order by a.id")
    List<StudyAttempt> lockFamily(@Param("participant") UUID participant);
    @Query("select a.agentId from StudyAttempt a where a.agentId is not null")
    Set<UUID> agentIds();
}
