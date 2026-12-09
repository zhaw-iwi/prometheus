package ch.zhaw.prometheus.application.study;
import java.util.*;
import org.springframework.data.jpa.repository.*;
public interface StudyArenaStepRepository extends JpaRepository<StudyArenaStep,UUID> {
    Optional<StudyArenaStep> findByCaseIdAndStepNumber(UUID caseId,int step);
    List<StudyArenaStep> findByCaseIdOrderByStepNumber(UUID caseId);
}
