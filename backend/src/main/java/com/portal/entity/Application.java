package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "applications", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "opportunity_type", "opportunity_id"}))
public class Application {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false, length = 20) public String opportunityType;
    @Column(nullable = false) public Long opportunityId;
    @Column(nullable = false, length = 30) public String status = "APPLIED";
    @Column(nullable = false) public Instant appliedAt = Instant.now();
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
