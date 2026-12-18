package com.portal.repository;

import com.portal.entity.MarketplaceRequest;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketplaceRequestRepository extends JpaRepository<MarketplaceRequest, Long> {
    List<MarketplaceRequest> findByProposal_IdOrderByCreatedAtDesc(Long proposalId);
    List<MarketplaceRequest> findByCompany_IdOrderByCreatedAtDesc(Long companyId);
}
