package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "industry_challenges")
public class IndustryChallenge {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "company_id", nullable = false) public Company company;
    @Column(nullable = false, length = 180) public String title;
    @Column(nullable = false, length = 100) public String domain;
    @Column(nullable = false, length = 500) public String requiredSkills;
    @Column(nullable = false, length = 2000) public String problemStatement;
    @Column(nullable = false) public LocalDate deadline;
    @Column(length = 200) public String prizeOrReward;
    @Column(nullable = false, length = 30) public String status = "OPEN";
    @Column(nullable = false) public Instant createdAt = Instant.now();
}
