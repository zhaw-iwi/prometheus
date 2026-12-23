package ch.zhaw.prometheus.application.study;
import java.util.*;
import org.springframework.data.jpa.repository.*;
public interface StudyArenaCaseRepository extends JpaRepository<StudyArenaCase,UUID> {
    List<StudyArenaCase> findByEntryIdOrderByCreatedAt(UUID entry);
    @Query("select c.agentId from StudyArenaCase c") List<UUID> agentIds();
    @Query("select c.id from StudyArenaCase c, StudyArenaEntry e, StudyAttempt a where c.entryId=e.id and e.attemptId=a.id and a.stage=:stage and c.status in :statuses order by e.ordinal desc, c.createdAt, c.id")
    List<UUID> outstanding(StudyAttempt.Stage stage,Collection<StudyArenaCase.Status> statuses,org.springframework.data.domain.Pageable page);
}
