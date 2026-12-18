package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "od_leave_requests")
public class LeaveRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false, length = 20) public String requestType = "OD";
    @Column(nullable = false) public LocalDate fromDate;
    @Column(nullable = false) public LocalDate toDate;
    @Column(nullable = false, length = 500) public String reason;
    @Column(nullable = false, length = 20) public String status = "PENDING";
    @Column(length = 160) public String reviewerNote;
    @Column(nullable = false) public Instant createdAt = Instant.now();
}
