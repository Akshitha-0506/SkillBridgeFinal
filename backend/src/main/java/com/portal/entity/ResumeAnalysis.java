package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "resume_analyses")
public class ResumeAnalysis {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(length = 180) public String fileName;
    @Column(length = 120) public String targetRole;
    @Column(nullable = false, columnDefinition = "TEXT") public String resumeText;
    @Column(nullable = false) public Integer atsScore;
    @Column(length = 1000) public String extractedSkills;
    @Column(length = 1000) public String missingSkills;
    @Column(length = 2000) public String strengths;
    @Column(length = 2000) public String improvements;
    @Column(length = 1000) public String summary;
    @Column(nullable = false) public Instant analyzedAt = Instant.now();
}
