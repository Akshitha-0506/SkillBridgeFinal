package com.portal.repository;

import com.portal.entity.MentoringRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MentoringRecordRepository extends JpaRepository<MentoringRecord, Long> {
    List<MentoringRecord> findByStudent_IdOrderBySessionDateDesc(Long studentId);
    List<MentoringRecord> findByStudent_CollegeNameContainingIgnoreCaseOrderBySessionDateDesc(String collegeName);
}
