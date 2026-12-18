package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications")
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "user_id", nullable = false) public User user;
    @Column(nullable = false, length = 500) public String message;
    @Column(nullable = false) public Instant createdAt = Instant.now();
    @Column(name = "is_read", nullable = false) public boolean read = false;
}
