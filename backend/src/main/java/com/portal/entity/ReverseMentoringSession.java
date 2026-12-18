package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "reverse_mentoring_sessions")
public class ReverseMentoringSession {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "host_user_id", nullable = false) public User hostUser;
    @Column(nullable = false, length = 140) public String hostName;
    @Column(nullable = false, length = 30) public String direction; // STUDENT_DEMO, INDUSTRY_MENTOR
    @Column(nullable = false, length = 180) public String topic;
    @Column(nullable = false) public LocalDateTime scheduledAt;
    @Column(length = 1000) public String notes;
    @Column(nullable = false, length = 30) public String status = "SCHEDULED"; // SCHEDULED, COMPLETED
    @Column(length = 1000) public String feedback;
    @Column(nullable = false) public Instant createdAt = Instant.now();
}
