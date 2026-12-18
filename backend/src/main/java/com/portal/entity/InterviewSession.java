package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "interview_sessions")
public class InterviewSession {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false, length = 100) public String targetRole;
    @Column(nullable = false, length = 40) public String category; // TECHNICAL, HR, COMPANY, ROLE
    @Column(length = 120) public String companyFocus;
    @Column(nullable = false, length = 2000) public String questionsText;
    @Column(nullable = false, length = 3000) public String answersText;
    @Column(nullable = false) public Integer readinessScore;
    @Column(nullable = false, length = 1500) public String feedback;
    @Column(nullable = false) public Instant practicedAt = Instant.now();
}
