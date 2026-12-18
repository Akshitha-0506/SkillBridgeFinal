package com.portal.repository;

import com.portal.entity.AcademicRecord;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcademicRecordRepository extends JpaRepository<AcademicRecord, Long> {
    List<AcademicRecord> findByStudent_IdOrderBySemesterAsc(Long studentId);
    Optional<AcademicRecord> findByStudent_IdAndSemester(Long studentId, Integer semester);
}
