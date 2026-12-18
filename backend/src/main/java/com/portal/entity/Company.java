package com.portal.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "companies")
public class Company {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @OneToOne(optional = false) @JoinColumn(name = "user_id", nullable = false, unique = true) public User user;
    @Column(nullable = false) public String companyName;
    @Column(nullable = false) public String industryType;
    @Column(length = 255) public String website;
    @Column(nullable = false) public String location;
    @Column(nullable = false, length = 30) public String contactNumber;
    @Column(length = 3000) public String description;
    @Column(length = 2048) public String logoUrl;
    @Column(length = 120) public String hrName;
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
