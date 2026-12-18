package com.intellihire.skill.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "skill_synonyms")
public class SkillSynonym {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Column(name = "synonym", nullable = false, unique = true, length = 120)
    private String synonym;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected SkillSynonym() {
    }

    public SkillSynonym(Skill skill, String synonym) {
        this.skill = skill;
        this.synonym = synonym;
    }

    public Long getId() {
        return id;
    }

    public Skill getSkill() {
        return skill;
    }

    public String getSynonym() {
        return synonym;
    }
}
