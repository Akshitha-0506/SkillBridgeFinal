package com.portal.repository;

import com.portal.entity.Interview;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewRepository extends JpaRepository<Interview, Long> {
    List<Interview> findByCompany_IdOrderByScheduledAtAsc(Long companyId);
    List<Interview> findByStudent_IdOrderByScheduledAtAsc(Long studentId);
    List<Interview> findByApplication_Id(Long applicationId);
}
