package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "interviews")
public class Interview {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "application_id", nullable = false) public Application application;
    @ManyToOne(optional = false) @JoinColumn(name = "company_id", nullable = false) public Company company;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false, length = 120) public String roundName;
    @Column(nullable = false) public LocalDateTime scheduledAt;
    @Column(nullable = false, length = 30) public String mode = "ONLINE";
    @Column(length = 500) public String locationOrLink;
    @Column(nullable = false, length = 30) public String status = "SCHEDULED";
    @Column(length = 1000) public String feedback;
    @Column(nullable = false) public Instant createdAt = Instant.now();
}
