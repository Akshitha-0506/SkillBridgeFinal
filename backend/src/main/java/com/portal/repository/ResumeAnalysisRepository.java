package com.portal.repository;

import com.portal.entity.ResumeAnalysis;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeAnalysisRepository extends JpaRepository<ResumeAnalysis, Long> {
    Optional<ResumeAnalysis> findTopByStudent_IdOrderByAnalyzedAtDesc(Long studentId);
}
