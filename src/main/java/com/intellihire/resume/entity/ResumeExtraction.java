package com.intellihire.resume.entity;

import com.intellihire.common.BaseEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "resume_extractions")
public class ResumeExtraction extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id", nullable = false, unique = true)
    private Resume resume;

    @Lob
    @Column(name = "raw_text", columnDefinition = "LONGTEXT")
    private String rawText;

    @Column(name = "extracted_json", columnDefinition = "JSON")
    private String extractedJson;

    @Column(name = "corrected_json", columnDefinition = "JSON")
    private String correctedJson;

    @Column(name = "is_verified_by_candidate", nullable = false)
    private boolean verifiedByCandidate = false;

    protected ResumeExtraction() {
    }

    public ResumeExtraction(Resume resume, String rawText, String extractedJson) {
        this.resume = resume;
        this.rawText = rawText;
        this.extractedJson = extractedJson;
    }

    public Long getId() {
        return id;
    }

    public Resume getResume() {
        return resume;
    }

    public String getRawText() {
        return rawText;
    }

    public String getExtractedJson() {
        return extractedJson;
    }

    public String getCorrectedJson() {
        return correctedJson;
    }

    public void setCorrectedJson(String correctedJson) {
        this.correctedJson = correctedJson;
    }

    public boolean isVerifiedByCandidate() {
        return verifiedByCandidate;
    }

    public void setVerifiedByCandidate(boolean verifiedByCandidate) {
        this.verifiedByCandidate = verifiedByCandidate;
    }
}
