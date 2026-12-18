package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "marketplace_proposals")
public class MarketplaceProposal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "college_id", nullable = false) public College college;
    @Column(nullable = false, length = 40) public String proposalType; // PROJECT, RESEARCH, INNOVATION, EXPERTISE
    @Column(nullable = false, length = 180) public String title;
    @Column(nullable = false, length = 100) public String domain;
    @Column(nullable = false, length = 2000) public String summary;
    @Column(length = 400) public String requiredSupport;
    @Column(nullable = false, length = 30) public String status = "OPEN";
    @Column(nullable = false) public Instant createdAt = Instant.now();
}
