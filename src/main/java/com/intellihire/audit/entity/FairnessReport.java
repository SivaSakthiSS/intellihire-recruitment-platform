package com.intellihire.audit.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "fairness_reports")
public class FairnessReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "generated_by", nullable = false)
    private Long generatedBy;

    @Column(name = "scope", nullable = false, length = 120)
    private String scope;

    @Column(name = "sample_size", nullable = false)
    private int sampleSize;

    @Column(name = "perturbation_pass_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal perturbationPassRate;

    @Column(name = "max_score_drift", nullable = false, precision = 5, scale = 2)
    private BigDecimal maxScoreDrift;

    @Column(name = "findings_json", nullable = false, columnDefinition = "JSON")
    private String findingsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected FairnessReport() {
    }

    public FairnessReport(Long generatedBy, String scope, int sampleSize,
                          BigDecimal perturbationPassRate, BigDecimal maxScoreDrift, String findingsJson) {
        this.generatedBy = generatedBy;
        this.scope = scope;
        this.sampleSize = sampleSize;
        this.perturbationPassRate = perturbationPassRate;
        this.maxScoreDrift = maxScoreDrift;
        this.findingsJson = findingsJson;
    }

    public Long getId() {
        return id;
    }

    public Long getGeneratedBy() {
        return generatedBy;
    }

    public String getScope() {
        return scope;
    }

    public int getSampleSize() {
        return sampleSize;
    }

    public BigDecimal getPerturbationPassRate() {
        return perturbationPassRate;
    }

    public BigDecimal getMaxScoreDrift() {
        return maxScoreDrift;
    }

    public String getFindingsJson() {
        return findingsJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
