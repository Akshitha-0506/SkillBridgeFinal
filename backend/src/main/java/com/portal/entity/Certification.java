package com.portal.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "certifications")
public class Certification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id", nullable = false) public Student student;
    @Column(nullable = false) public String title;
    @Column(nullable = false) public String issuer;
    @Column(nullable = false) public LocalDate issuedOn;
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
