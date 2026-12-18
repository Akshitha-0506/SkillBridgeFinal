package com.portal.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "internships")
public class Internship {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "company_id", nullable = false) public Company company;
    @Column(nullable = false) public String title;
    @Column(nullable = false, length = 1000) public String requiredSkills;
    @Column(nullable = false) public String duration;
    @Column(nullable = false, length = 500) public String eligibility;
    @Column(nullable = false, length = 3000) public String description;
    @Column(precision = 4, scale = 2) public java.math.BigDecimal minCgpa;
    @Column(length = 100) public String stipend;
    @Column(nullable = false) public LocalDate deadline;
    @Column(nullable = false) public LocalDate createdAt = LocalDate.now();
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
