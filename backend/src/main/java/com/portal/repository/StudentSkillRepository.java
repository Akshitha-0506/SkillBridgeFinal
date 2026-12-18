package com.portal.repository;

import com.portal.entity.StudentSkill;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentSkillRepository extends JpaRepository<StudentSkill, Long> {
    List<StudentSkill> findByStudent_Id(Long studentId);
    boolean existsByStudent_IdAndSkill_Id(Long studentId, Long skillId);
}
