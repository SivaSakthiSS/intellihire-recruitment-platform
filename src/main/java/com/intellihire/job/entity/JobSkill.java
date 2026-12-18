package com.intellihire.job.entity;

import com.intellihire.skill.entity.Skill;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "job_skills", uniqueConstraints = {
        @UniqueConstraint(name = "uk_job_skills", columnNames = {"job_id", "skill_id"})
})
public class JobSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(name = "requirement_type", nullable = false, length = 20)
    private SkillRequirementType requirementType = SkillRequirementType.REQUIRED;

    @Column(name = "min_years", precision = 4, scale = 1)
    private BigDecimal minYears;

    @Column(name = "weight", nullable = false, precision = 4, scale = 2)
    private BigDecimal weight = BigDecimal.ONE;

    protected JobSkill() {
    }

    public JobSkill(Job job, Skill skill, SkillRequirementType requirementType, BigDecimal minYears, BigDecimal weight) {
        this.job = job;
        this.skill = skill;
        this.requirementType = requirementType != null ? requirementType : SkillRequirementType.REQUIRED;
        this.minYears = minYears;
        this.weight = weight != null ? weight : BigDecimal.ONE;
    }

    public Long getId() {
        return id;
    }

    public Job getJob() {
        return job;
    }

    public Skill getSkill() {
        return skill;
    }

    public SkillRequirementType getRequirementType() {
        return requirementType;
    }

    public BigDecimal getMinYears() {
        return minYears;
    }

    public BigDecimal getWeight() {
        return weight;
    }
}
