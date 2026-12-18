package com.portal.repository;

import com.portal.entity.AttendanceRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {
    List<AttendanceRecord> findByStudent_IdOrderByRecordedOnDesc(Long studentId);
}
