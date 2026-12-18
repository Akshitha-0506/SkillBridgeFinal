package com.portal.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "academic_records", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "semester"}))
public class AcademicRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false) public Integer semester;
    @Column(nullable = false, precision = 4, scale = 2) public BigDecimal cgpa;
    @Column(nullable = false, precision = 5, scale = 2) public BigDecimal attendancePercentage;
    @Column(nullable = false) public Integer backlogs;
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
