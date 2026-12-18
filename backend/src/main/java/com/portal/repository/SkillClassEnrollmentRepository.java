package com.portal.repository;

import com.portal.entity.SkillClassEnrollment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillClassEnrollmentRepository extends JpaRepository<SkillClassEnrollment, Long> {
    List<SkillClassEnrollment> findByStudent_IdOrderByEnrolledAtDesc(Long studentId);
    List<SkillClassEnrollment> findBySkillClass_Id(Long skillClassId);
    Optional<SkillClassEnrollment> findBySkillClass_IdAndStudent_Id(Long skillClassId, Long studentId);
    long countBySkillClass_Id(Long skillClassId);
}
