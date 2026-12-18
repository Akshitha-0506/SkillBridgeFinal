package com.portal.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "projects")
public class Project {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false) public String title;
    @Column(nullable = false, length = 2000) public String summary;
    @Column(length = 500) public String technologies;
    @Column(nullable = false) public LocalDate completedOn;
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
