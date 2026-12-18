package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "challenge_submissions")
public class ChallengeSubmission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "challenge_id", nullable = false) public IndustryChallenge challenge;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false, length = 140) public String teamOrSoloName;
    @Column(nullable = false, length = 2000) public String solutionSummary;
    @Column(length = 500) public String repoOrDemoUrl;
    public Integer score;
    @Column(nullable = false, length = 30) public String status = "SUBMITTED"; // SUBMITTED, REVIEWED, SHORTLISTED, WINNER
    @Column(length = 600) public String feedback;
    @Column(nullable = false) public Instant submittedAt = Instant.now();
}
