package com.portal.repository;

import com.portal.entity.ReverseMentoringSession;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReverseMentoringSessionRepository extends JpaRepository<ReverseMentoringSession, Long> {
    List<ReverseMentoringSession> findAllByOrderByScheduledAtAsc();
}
