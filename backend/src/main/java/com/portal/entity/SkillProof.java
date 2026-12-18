package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "skill_proofs")
public class SkillProof {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false, length = 120) public String skillName;
    @Column(nullable = false, length = 40) public String proofType; // PROJECT, GITHUB, CERTIFICATE, ASSIGNMENT, DEMO
    @Column(nullable = false, length = 180) public String title;
    @Column(length = 500) public String evidenceUrl;
    @Column(length = 1500) public String description;
    @Column(nullable = false, length = 30) public String status = "PENDING"; // PENDING, VERIFIED, REJECTED
    @Column(length = 160) public String evaluatorName;
    @Column(length = 600) public String evaluatorFeedback;
    @Column(nullable = false) public Instant submittedAt = Instant.now();
    public Instant reviewedAt;
}
