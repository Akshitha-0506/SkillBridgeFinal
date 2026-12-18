package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "assessment_attempts")
public class AssessmentAttempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false, length = 80) public String assessmentKey;
    @Column(nullable = false, length = 160) public String title;
    @Column(nullable = false, length = 40) public String category;
    @Column(nullable = false) public Integer score;
    @Column(nullable = false) public Integer maxScore;
    @Column(nullable = false) public Integer percentage;
    @Column(nullable = false) public boolean passed;
    @Column(length = 1000) public String feedback;
    @Column(nullable = false) public Instant completedAt = Instant.now();
}
