package ch.zhaw.prometheus.application.study;
import java.util.*;
import org.springframework.data.jpa.repository.*;
public interface StudyArenaEntryRepository extends JpaRepository<StudyArenaEntry,UUID> {
    Optional<StudyArenaEntry> findByAttemptIdAndRequestId(UUID attempt,UUID request);
    List<StudyArenaEntry> findByAttemptIdOrderByOrdinal(UUID attempt);
}
