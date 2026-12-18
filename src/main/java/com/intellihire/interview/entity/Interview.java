package com.intellihire.interview.entity;

import com.intellihire.application.entity.Application;
import com.intellihire.common.BaseEntity;
import com.intellihire.user.entity.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "interviews")
public class Interview extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scheduled_by", nullable = false)
    private User scheduledBy;

    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes = 45;

    @Enumerated(EnumType.STRING)
    @Column(name = "mode", nullable = false, length = 30)
    private InterviewMode mode = InterviewMode.VIDEO;

    @Column(name = "meeting_link_or_location", length = 500)
    private String meetingLinkOrLocation;

    @Column(name = "interviewer_names", length = 300)
    private String interviewerNames;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private InterviewStatus status = InterviewStatus.SCHEDULED;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    protected Interview() {
    }

    public Interview(Application application, User scheduledBy, Instant scheduledAt,
                     int durationMinutes, InterviewMode mode, String meetingLinkOrLocation,
                     String interviewerNames, String notes) {
        this.application = application;
        this.scheduledBy = scheduledBy;
        this.scheduledAt = scheduledAt;
        this.durationMinutes = durationMinutes;
        this.mode = mode != null ? mode : InterviewMode.VIDEO;
        this.meetingLinkOrLocation = meetingLinkOrLocation;
        this.interviewerNames = interviewerNames;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public Application getApplication() {
        return application;
    }

    public User getScheduledBy() {
        return scheduledBy;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public InterviewMode getMode() {
        return mode;
    }

    public String getMeetingLinkOrLocation() {
        return meetingLinkOrLocation;
    }

    public String getInterviewerNames() {
        return interviewerNames;
    }

    public InterviewStatus getStatus() {
        return status;
    }

    public void setStatus(InterviewStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }
}
