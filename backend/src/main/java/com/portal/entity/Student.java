package com.portal.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "students")
public class Student {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @OneToOne(optional = false) @JoinColumn(name = "user_id", nullable = false, unique = true) public User user;
    @Column(nullable = false) public String fullName;
    @Column(nullable = false) public String rollNumber;
    @Column(nullable = false) public String collegeName;
    @Column(nullable = false) public String branch;
    @Column(nullable = false) public Integer yearOfStudy;
    @Column(nullable = false, length = 30) public String phoneNumber;
    @Column(length = 120) public String department;
    @Column(length = 120) public String course;
    @Column(precision = 4, scale = 2) public java.math.BigDecimal cgpa;
    @Column(length = 2048) public String profilePhotoUrl;
    public Integer batch;
    public Integer semester;
    @Column(precision = 5, scale = 2) public java.math.BigDecimal attendancePercentage;
    public Integer activeBacklogs;
    @Column(length = 30) public String placementStatus;
    @Column(length = 30) public String verificationStatus = "PENDING";
    @Column(length = 500) public String verificationNotes;
    @Column(length = 64) public String passportToken;
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
