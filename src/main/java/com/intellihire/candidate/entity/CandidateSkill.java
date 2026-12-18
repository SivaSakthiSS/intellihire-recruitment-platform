package com.intellihire.candidate.entity;

import com.intellihire.common.BaseEntity;
import com.intellihire.skill.entity.Skill;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "candidate_skills", uniqueConstraints = {
        @UniqueConstraint(name = "uk_candidate_skills", columnNames = {"candidate_id", "skill_id"})
})
public class CandidateSkill extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private CandidateProfile candidate;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(name = "proficiency_level", nullable = false, length = 30)
    private ProficiencyLevel proficiencyLevel = ProficiencyLevel.INTERMEDIATE;

    @Column(name = "years_of_experience", precision = 4, scale = 1)
    private BigDecimal yearsOfExperience;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 30)
    private SkillSource source = SkillSource.MANUAL;

    @Column(name = "confidence", precision = 4, scale = 3)
    private BigDecimal confidence;

    protected CandidateSkill() {
    }

    public CandidateSkill(CandidateProfile candidate, Skill skill, ProficiencyLevel proficiencyLevel,
                          BigDecimal yearsOfExperience, SkillSource source, BigDecimal confidence) {
        this.candidate = candidate;
        this.skill = skill;
        this.proficiencyLevel = proficiencyLevel != null ? proficiencyLevel : ProficiencyLevel.INTERMEDIATE;
        this.yearsOfExperience = yearsOfExperience;
        this.source = source != null ? source : SkillSource.MANUAL;
        this.confidence = confidence;
    }

    public Long getId() {
        return id;
    }

    public CandidateProfile getCandidate() {
        return candidate;
    }

    public Skill getSkill() {
        return skill;
    }

    public ProficiencyLevel getProficiencyLevel() {
        return proficiencyLevel;
    }

    public void setProficiencyLevel(ProficiencyLevel proficiencyLevel) {
        this.proficiencyLevel = proficiencyLevel;
    }

    public BigDecimal getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(BigDecimal yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public SkillSource getSource() {
        return source;
    }

    public void setSource(SkillSource source) {
        this.source = source;
    }

    public BigDecimal getConfidence() {
        return confidence;
    }

    public void setConfidence(BigDecimal confidence) {
        this.confidence = confidence;
    }
}
