package com.portal.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "faculty")
public class Faculty {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "college_id", nullable = false) public College college;
    @Column(nullable = false, length = 120) public String name;
    @Column(nullable = false, length = 160) public String email;
    @Column(nullable = false, length = 120) public String department;
    @Column(nullable = false, length = 100) public String designation = "Assistant Professor";
    @Column(length = 200) public String specialization;
    @Column(nullable = false) public boolean mentor = true;
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
