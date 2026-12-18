package com.portal.repository;

import com.portal.entity.InternshipMilestone;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InternshipMilestoneRepository extends JpaRepository<InternshipMilestone, Long> {
    List<InternshipMilestone> findByStudent_IdOrderByWeekNumberAsc(Long studentId);
    List<InternshipMilestone> findByCompany_IdOrderByUpdatedAtDesc(Long companyId);
    List<InternshipMilestone> findAllByOrderByUpdatedAtDesc();
}
