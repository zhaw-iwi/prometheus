package ch.zhaw.prometheus.application.study;

import java.util.*;
import jakarta.persistence.*;

@Entity
@Table(name = "study_cohort")
public class StudyCohort {
    @Id UUID id;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) StudyAttempt.Mode mode;
    @Column(nullable=false,length=100) String name;
    @Column(nullable=false,length=64) String tasks;
    @Column(length=64) String materialsVersion;
    protected StudyCohort() {}
    List<String> scenarios() { return List.of(tasks.split(",")); }
}
