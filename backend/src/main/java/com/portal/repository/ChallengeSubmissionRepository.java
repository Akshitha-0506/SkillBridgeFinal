package com.portal.repository;

import com.portal.entity.ChallengeSubmission;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChallengeSubmissionRepository extends JpaRepository<ChallengeSubmission, Long> {
    List<ChallengeSubmission> findByChallenge_IdOrderBySubmittedAtDesc(Long challengeId);
    List<ChallengeSubmission> findByStudent_IdOrderBySubmittedAtDesc(Long studentId);
    long countByStatusIn(List<String> statuses);
}
