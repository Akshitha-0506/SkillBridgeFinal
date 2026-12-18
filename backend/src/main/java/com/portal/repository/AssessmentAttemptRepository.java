package com.portal.repository;

import com.portal.entity.AssessmentAttempt;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentAttemptRepository extends JpaRepository<AssessmentAttempt, Long> {
    List<AssessmentAttempt> findByStudent_IdOrderByCompletedAtDesc(Long studentId);
    List<AssessmentAttempt> findTop30ByOrderByCompletedAtDesc();
}
