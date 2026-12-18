package com.portal.repository;

import com.portal.entity.Placement;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlacementRepository extends JpaRepository<Placement, Long> {
    List<Placement> findByCompany_Id(Long companyId);
    List<Placement> findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate date);
}
