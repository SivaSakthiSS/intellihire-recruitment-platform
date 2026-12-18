package com.intellihire.explanation.entity;

import com.intellihire.candidate.entity.CandidateProfile;
import com.intellihire.common.BaseEntity;
import com.intellihire.job.entity.Job;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "match_results")
public class MatchResult extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private CandidateProfile candidate;

    @Column(name = "application_id")
    private Long applicationId;

    @Column(name = "overall_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal overallScore;

    @Column(name = "semantic_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal semanticScore;

    @Column(name = "skill_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal skillScore;

    @Column(name = "experience_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal experienceScore;

    @Column(name = "education_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal educationScore;

    @Column(name = "project_cert_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal projectCertScore;

    @Column(name = "algorithm_version", nullable = false, length = 40)
    private String algorithmVersion;

    @Column(name = "weights_snapshot_json", nullable = false, columnDefinition = "JSON")
    private String weightsSnapshotJson;

    @Column(name = "processing_time_ms", nullable = false)
    private long processingTimeMs;

    @OneToOne(mappedBy = "matchResult", cascade = CascadeType.ALL, orphanRemoval = true)
    private MatchExplanation explanation;

    protected MatchResult() {
    }

    public MatchResult(
            Job job,
            CandidateProfile candidate,
            Long applicationId,
            BigDecimal overallScore,
            BigDecimal semanticScore,
            BigDecimal skillScore,
            BigDecimal experienceScore,
            BigDecimal educationScore,
            BigDecimal projectCertScore,
            String algorithmVersion,
            String weightsSnapshotJson,
            long processingTimeMs
    ) {
        this.job = job;
        this.candidate = candidate;
        this.applicationId = applicationId;
        this.overallScore = overallScore;
        this.semanticScore = semanticScore;
        this.skillScore = skillScore;
        this.experienceScore = experienceScore;
        this.educationScore = educationScore;
        this.projectCertScore = projectCertScore;
        this.algorithmVersion = algorithmVersion;
        this.weightsSnapshotJson = weightsSnapshotJson;
        this.processingTimeMs = processingTimeMs;
    }

    public Long getId() {
        return id;
    }

    public Job getJob() {
        return job;
    }

    public CandidateProfile getCandidate() {
        return candidate;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public BigDecimal getOverallScore() {
        return overallScore;
    }

    public BigDecimal getSemanticScore() {
        return semanticScore;
    }

    public BigDecimal getSkillScore() {
        return skillScore;
    }

    public BigDecimal getExperienceScore() {
        return experienceScore;
    }

    public BigDecimal getEducationScore() {
        return educationScore;
    }

    public BigDecimal getProjectCertScore() {
        return projectCertScore;
    }

    public String getAlgorithmVersion() {
        return algorithmVersion;
    }

    public String getWeightsSnapshotJson() {
        return weightsSnapshotJson;
    }

    public long getProcessingTimeMs() {
        return processingTimeMs;
    }

    public MatchExplanation getExplanation() {
        return explanation;
    }

    public void setExplanation(MatchExplanation explanation) {
        this.explanation = explanation;
    }
}
