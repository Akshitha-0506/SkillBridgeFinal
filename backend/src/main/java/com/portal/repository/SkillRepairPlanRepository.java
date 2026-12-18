package com.portal.repository;

import com.portal.entity.SkillRepairPlan;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillRepairPlanRepository extends JpaRepository<SkillRepairPlan, Long> {
    List<SkillRepairPlan> findByStudent_IdOrderByCreatedAtDesc(Long studentId);
    Optional<SkillRepairPlan> findByStudent_IdAndSkillNameIgnoreCase(Long studentId, String skillName);
}
