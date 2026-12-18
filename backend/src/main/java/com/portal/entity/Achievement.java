package com.portal.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "achievements")
public class Achievement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false, length = 160) public String title;
    @Column(nullable = false, length = 50) public String category;
    @Column(length = 160) public String organization;
    @Column(length = 80) public String scoreOrRank;
    public LocalDate achievedOn;
    @Column(length = 1000) public String notes;
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
