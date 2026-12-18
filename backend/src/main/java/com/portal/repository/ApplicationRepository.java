package com.portal.repository;

import com.portal.entity.Application;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findByStudent_IdOrderByAppliedAtDesc(Long studentId);
    List<Application> findByOpportunityTypeAndOpportunityId(String type, Long opportunityId);
    Optional<Application> findByStudent_IdAndOpportunityTypeAndOpportunityId(Long studentId, String type, Long opportunityId);
    long countByOpportunityTypeAndOpportunityIdIn(String type, List<Long> opportunityIds);
    long countByStatusIgnoreCaseAndOpportunityTypeAndOpportunityIdIn(String status, String type, List<Long> opportunityIds);
}
