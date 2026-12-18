package com.portal.repository;

import com.portal.entity.MarketplaceProposal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketplaceProposalRepository extends JpaRepository<MarketplaceProposal, Long> {
    List<MarketplaceProposal> findAllByOrderByCreatedAtDesc();
    List<MarketplaceProposal> findByCollege_IdOrderByCreatedAtDesc(Long collegeId);
}
