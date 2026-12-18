package com.portal.repository;

import com.portal.entity.CompanyRequiredSkill;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRequiredSkillRepository extends JpaRepository<CompanyRequiredSkill, Long> {
    List<CompanyRequiredSkill> findByCompany_Id(Long companyId);
    boolean existsByCompany_IdAndSkill_Id(Long companyId, Long skillId);
}
