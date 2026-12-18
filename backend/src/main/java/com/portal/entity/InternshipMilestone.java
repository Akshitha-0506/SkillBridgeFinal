package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "internship_milestones")
public class InternshipMilestone {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @ManyToOne @JoinColumn(name = "company_id") public Company company;
    public Long applicationId;
    @Column(nullable = false) public Integer weekNumber;
    @Column(nullable = false, length = 160) public String title;
    @Column(length = 1000) public String mentorTask;
    @Column(length = 1500) public String reportText;
    @Column(length = 500) public String artifactUrl;
    @Column(nullable = false, length = 30) public String status = "SUBMITTED"; // ASSIGNED, SUBMITTED, APPROVED, REVISION_NEEDED
    public Integer mentorRating;
    @Column(length = 1000) public String mentorFeedback;
    @Column(nullable = false) public Instant updatedAt = Instant.now();
}
