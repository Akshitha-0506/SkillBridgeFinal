package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "marketplace_requests")
public class MarketplaceRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "proposal_id", nullable = false) public MarketplaceProposal proposal;
    @ManyToOne(optional = false) @JoinColumn(name = "company_id", nullable = false) public Company company;
    @Column(nullable = false, length = 40) public String requestType; // SPONSOR, COLLABORATE, MENTOR, INTERNSHIP_OFFER
    @Column(nullable = false, length = 1000) public String message;
    @Column(nullable = false, length = 30) public String status = "PENDING"; // PENDING, APPROVED, DECLINED
    @Column(nullable = false) public Instant createdAt = Instant.now();
}
