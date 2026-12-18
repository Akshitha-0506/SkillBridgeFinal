package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "tracked_external_jobs")
public class TrackedExternalJob {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false, length = 80) public String externalId;
    @Column(nullable = false, length = 60) public String portalName;
    @Column(nullable = false, length = 180) public String title;
    @Column(nullable = false, length = 160) public String companyName;
    @Column(length = 120) public String location;
    @Column(length = 40) public String jobType;
    @Column(length = 500) public String applyUrl;
    @Column(nullable = false, length = 40) public String status = "SAVED";
    @Column(nullable = false) public Instant trackedAt = Instant.now();
}
