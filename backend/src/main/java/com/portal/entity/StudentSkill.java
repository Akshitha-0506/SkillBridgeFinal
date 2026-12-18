package com.portal.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "student_skills", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "skill_id"}))
public class StudentSkill {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @ManyToOne(optional = false) @JoinColumn(name = "skill_id", nullable = false) public Skill skill;
    @Column(length = 30) public String proficiency = "INTERMEDIATE";
}
