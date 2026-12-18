package com.portal.repository;

import com.portal.entity.SkillProof;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillProofRepository extends JpaRepository<SkillProof, Long> {
    List<SkillProof> findByStudent_IdOrderBySubmittedAtDesc(Long studentId);
    List<SkillProof> findAllByOrderBySubmittedAtDesc();
    long countByStudent_IdAndStatus(Long studentId, String status);
    long countByStatus(String status);
}
