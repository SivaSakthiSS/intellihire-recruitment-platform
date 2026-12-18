package com.intellihire.application.entity;

import com.intellihire.common.BaseEntity;
import com.intellihire.recruiter.entity.RecruiterProfile;
import jakarta.persistence.*;

@Entity
@Table(name = "recruiter_feedback")
public class RecruiterFeedback extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recruiter_id", nullable = false)
    private RecruiterProfile recruiter;

    @Column(name = "rating")
    private Integer rating;

    @Enumerated(EnumType.STRING)
    @Column(name = "recommendation", length = 40)
    private FeedbackRecommendation recommendation;

    @Column(name = "override_reason", length = 500)
    private String overrideReason;

    @Column(name = "internal_notes", columnDefinition = "TEXT")
    private String internalNotes;

    protected RecruiterFeedback() {
    }

    public RecruiterFeedback(Application application, RecruiterProfile recruiter, Integer rating,
                             FeedbackRecommendation recommendation, String overrideReason, String internalNotes) {
        this.application = application;
        this.recruiter = recruiter;
        this.rating = rating;
        this.recommendation = recommendation;
        this.overrideReason = overrideReason;
        this.internalNotes = internalNotes;
    }

    public Long getId() {
        return id;
    }

    public Application getApplication() {
        return application;
    }

    public RecruiterProfile getRecruiter() {
        return recruiter;
    }

    public Integer getRating() {
        return rating;
    }

    public FeedbackRecommendation getRecommendation() {
        return recommendation;
    }

    public String getOverrideReason() {
        return overrideReason;
    }

    public String getInternalNotes() {
        return internalNotes;
    }
}
