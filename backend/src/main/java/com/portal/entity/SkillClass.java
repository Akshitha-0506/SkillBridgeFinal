package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "skill_classes")
public class SkillClass {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne @JoinColumn(name = "company_id") public Company company;
    @ManyToOne @JoinColumn(name = "college_id") public College college;
    @Column(length = 30) public String hostRole = "COMPANY"; // COMPANY or COLLEGE
    @Column(length = 180) public String organizationName;
    @Column(nullable = false, length = 180) public String title;
    @Column(nullable = false, length = 120) public String skillName;
    @Column(nullable = false, length = 30) public String category = "TECHNICAL";
    @Column(nullable = false, length = 120) public String instructorName;
    @Column(nullable = false) public LocalDateTime scheduleDate;
    @Column(nullable = false, length = 80) public String duration;
    @Column(nullable = false, length = 30) public String mode = "ONLINE";
    @Column(length = 50) public String platform = "Google Meet"; // Google Meet, Zoom, Microsoft Teams
    @Column(length = 500) public String meetingLinkOrVenue;
    @Column(length = 500) public String materialUrl;
    @Column(length = 500) public String recordingUrl;
    @Column(length = 30) public String classStatus = "UPCOMING"; // UPCOMING, ONGOING, COMPLETED
    @Column(nullable = false, length = 1500) public String description;
    public Integer maxSeats;
    @Column(nullable = false) public Instant createdAt = Instant.now();
}
