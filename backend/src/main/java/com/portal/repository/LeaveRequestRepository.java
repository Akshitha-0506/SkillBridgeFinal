package com.portal.repository;

import com.portal.entity.LeaveRequest;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findByStudent_IdOrderByCreatedAtDesc(Long studentId);
    List<LeaveRequest> findByStudent_CollegeNameContainingIgnoreCaseOrderByCreatedAtDesc(String collegeName);
}
