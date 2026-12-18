package com.portal.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "departments", uniqueConstraints = @UniqueConstraint(columnNames = {"college_id", "name"}))
public class Department {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "college_id", nullable = false) public College college;
    @Column(nullable = false) public String name;
    @Column(length = 500) public String description;
}
