package com.portal.repository;

import com.portal.entity.InterviewSession;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewSessionRepository extends JpaRepository<InterviewSession, Long> {
    List<InterviewSession> findByStudent_IdOrderByPracticedAtDesc(Long studentId);
}
