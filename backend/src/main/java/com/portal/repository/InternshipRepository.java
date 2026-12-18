package com.portal.repository;

import com.portal.entity.Internship;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InternshipRepository extends JpaRepository<Internship, Long> {
    List<Internship> findByCompany_Id(Long companyId);
    List<Internship> findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate date);
}
