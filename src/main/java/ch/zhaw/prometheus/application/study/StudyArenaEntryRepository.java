package ch.zhaw.prometheus.application.study;
import java.util.*;
import org.springframework.data.jpa.repository.*;
public interface StudyArenaEntryRepository extends JpaRepository<StudyArenaEntry,UUID> {
    Optional<StudyArenaEntry> findByAttemptIdAndRequestId(UUID attempt,UUID request);
    Optional<StudyArenaEntry> findByAttemptIdAndOrdinal(UUID attempt,int ordinal);
    @Query("select e from StudyArenaEntry e where e.attemptId=?1 and e.ordinal>0 order by e.ordinal")
    List<StudyArenaEntry> participantEntries(UUID attempt);
}
