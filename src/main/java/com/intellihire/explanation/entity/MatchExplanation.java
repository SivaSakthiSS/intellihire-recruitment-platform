package com.intellihire.explanation.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "match_explanations")
public class MatchExplanation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_result_id", nullable = false, unique = true)
    private MatchResult matchResult;

    @Column(name = "matched_required_skills_json", nullable = false, columnDefinition = "JSON")
    private String matchedRequiredSkillsJson;

    @Column(name = "matched_preferred_skills_json", nullable = false, columnDefinition = "JSON")
    private String matchedPreferredSkillsJson;

    @Column(name = "missing_required_skills_json", nullable = false, columnDefinition = "JSON")
    private String missingRequiredSkillsJson;

    @Column(name = "missing_preferred_skills_json", nullable = false, columnDefinition = "JSON")
    private String missingPreferredSkillsJson;

    @Column(name = "positive_reasons_json", nullable = false, columnDefinition = "JSON")
    private String positiveReasonsJson;

    @Column(name = "improvement_areas_json", nullable = false, columnDefinition = "JSON")
    private String improvementAreasJson;

    @Column(name = "summary_text", nullable = false, columnDefinition = "TEXT")
    private String summaryText;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected MatchExplanation() {
    }

    public MatchExplanation(
            MatchResult matchResult,
            String matchedRequiredSkillsJson,
            String matchedPreferredSkillsJson,
            String missingRequiredSkillsJson,
            String missingPreferredSkillsJson,
            String positiveReasonsJson,
            String improvementAreasJson,
            String summaryText
    ) {
        this.matchResult = matchResult;
        this.matchedRequiredSkillsJson = matchedRequiredSkillsJson;
        this.matchedPreferredSkillsJson = matchedPreferredSkillsJson;
        this.missingRequiredSkillsJson = missingRequiredSkillsJson;
        this.missingPreferredSkillsJson = missingPreferredSkillsJson;
        this.positiveReasonsJson = positiveReasonsJson;
        this.improvementAreasJson = improvementAreasJson;
        this.summaryText = summaryText;
    }

    public Long getId() {
        return id;
    }

    public String getMatchedRequiredSkillsJson() {
        return matchedRequiredSkillsJson;
    }

    public String getMatchedPreferredSkillsJson() {
        return matchedPreferredSkillsJson;
    }

    public String getMissingRequiredSkillsJson() {
        return missingRequiredSkillsJson;
    }

    public String getMissingPreferredSkillsJson() {
        return missingPreferredSkillsJson;
    }

    public String getPositiveReasonsJson() {
        return positiveReasonsJson;
    }

    public String getImprovementAreasJson() {
        return improvementAreasJson;
    }

    public String getSummaryText() {
        return summaryText;
    }
}
