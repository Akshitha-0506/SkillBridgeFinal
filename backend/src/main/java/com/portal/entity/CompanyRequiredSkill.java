package com.portal.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "company_required_skills", uniqueConstraints = @UniqueConstraint(columnNames = {"company_id", "skill_id"}))
public class CompanyRequiredSkill {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "company_id", nullable = false) public Company company;
    @ManyToOne(optional = false) @JoinColumn(name = "skill_id", nullable = false) public Skill skill;
}
