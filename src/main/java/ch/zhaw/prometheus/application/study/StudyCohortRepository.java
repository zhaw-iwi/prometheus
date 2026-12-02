package ch.zhaw.prometheus.application.study;

import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface StudyCohortRepository extends JpaRepository<StudyCohort,UUID> {
    List<StudyCohort> findByModeOrderByNameAscIdAsc(StudyAttempt.Mode mode);

    @Modifying
    @Query(value="insert into study_cohort (id, mode, name, tasks, materials_version) values (:id, :mode, :name, :tasks, :version) on duplicate key update id=id",nativeQuery=true)
    void createIfAbsent(@Param("id") UUID id, @Param("mode") String mode, @Param("name") String name, @Param("tasks") String tasks,@Param("version") String version);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from StudyCohort c where c.id=:id")
    Optional<StudyCohort> lock(@Param("id") UUID id);
}
