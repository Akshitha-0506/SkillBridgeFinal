package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "skill_repair_plans")
public class SkillRepairPlan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false, length = 120) public String skillName;
    @Column(nullable = false, length = 400) public String learningTopics;
    @Column(nullable = false, length = 400) public String weeklyGoal;
    @Column(nullable = false, length = 600) public String practiceTasks; // pipe-separated tasks
    @Column(nullable = false, length = 300) public String miniProject;
    @Column(nullable = false) public Integer completedMask = 0; // bitmask of completed tasks
    @Column(nullable = false) public Integer totalTasks = 3;
    @Column(nullable = false) public Integer progressPercent = 0;
    @Column(nullable = false) public boolean reassessed = false;
    @Column(nullable = false) public Instant createdAt = Instant.now();
}
