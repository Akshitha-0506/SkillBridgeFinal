package com.portal.repository;

import com.portal.entity.SkillClass;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillClassRepository extends JpaRepository<SkillClass, Long> {
    List<SkillClass> findAllByOrderByScheduleDateAsc();
    List<SkillClass> findByCompany_IdOrderByScheduleDateAsc(Long companyId);
    List<SkillClass> findByCollege_IdOrderByScheduleDateAsc(Long collegeId);
}
