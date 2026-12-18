package com.portal.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "mentoring_records")
public class MentoringRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false) public LocalDate sessionDate;
    @Column(nullable = false, length = 120) public String mentorName;
    @Column(nullable = false, length = 1000) public String notes;
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
