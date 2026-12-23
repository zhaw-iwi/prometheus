package ch.zhaw.prometheus.application.study;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyRecordRepository extends JpaRepository<StudyRecord,Long> {
    Optional<StudyRecord> findByIdIs(UUID id);
    List<StudyRecord> findByAttemptIdOrderByAppendOrder(UUID attempt);
    Optional<StudyRecord> findByAttemptIdAndRecordKey(UUID attempt,String key);
    List<StudyRecord> findByAttemptIdAndKindOrderByAppendOrder(UUID attempt,String kind);
    long countByAttemptIdAndKind(UUID attempt,String kind);
}
