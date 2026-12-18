package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 160) public String email;
    @Column(nullable = false, length = 100) public String passwordHash;
    @Column(nullable = false, length = 20) public String role;
    @Column(nullable = false) public Instant createdAt = Instant.now();
    @Column(nullable = false, columnDefinition = "boolean default false") public boolean demoData;
}
