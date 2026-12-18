package com.portal.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "colleges")
public class College {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @OneToOne(optional = false) @JoinColumn(name = "user_id", nullable = false, unique = true) public User user;
    @Column(nullable = false) public String collegeName;
    @Column(nullable = false, unique = true) public String collegeId;
    @Column(nullable = false) public String universityName;
    @Column(nullable = false, length = 500) public String address;
    @Column(nullable = false, length = 30) public String contactNumber;
    @Column(length = 255) public String website;
    @Column(length = 3000) public String description;
    @Column(length = 2048) public String logoUrl;
    public Integer facultyCount;
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
