package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "skill_class_enrollments",
        uniqueConstraints = @UniqueConstraint(columnNames = {"skill_class_id", "student_id"}))
public class SkillClassEnrollment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "skill_class_id", nullable = false) public SkillClass skillClass;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false, length = 30) public String status = "ENROLLED"; // ENROLLED, COMPLETED
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean attended = false;
    public Instant attendedAt;
    @Column(nullable = false) public Instant enrolledAt = Instant.now();
    public Instant completedAt;
}
