package com.portal.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "attendance")
public class AttendanceRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false) public LocalDate recordedOn;
    @Column(nullable = false, precision = 5, scale = 2) public BigDecimal attendancePercentage;
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
