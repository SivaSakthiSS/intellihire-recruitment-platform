package com.intellihire.interview.service;

import com.intellihire.application.entity.Application;
import com.intellihire.application.entity.ApplicationStatus;
import com.intellihire.application.repository.ApplicationRepository;
import com.intellihire.exception.BusinessException;
import com.intellihire.exception.ResourceNotFoundException;
import com.intellihire.interview.dto.InterviewResponse;
import com.intellihire.interview.dto.ScheduleInterviewRequest;
import com.intellihire.interview.entity.Interview;
import com.intellihire.interview.entity.InterviewStatus;
import com.intellihire.interview.repository.InterviewRepository;
import com.intellihire.notification.entity.NotificationType;
import com.intellihire.notification.service.NotificationService;
import com.intellihire.recruiter.entity.RecruiterProfile;
import com.intellihire.recruiter.service.RecruiterProfileService;
import com.intellihire.security.UserPrincipal;
import com.intellihire.user.entity.User;
import com.intellihire.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InterviewService {

    private final InterviewRepository interviewRepository;
    private final ApplicationRepository applicationRepository;
    private final RecruiterProfileService recruiterProfileService;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public InterviewService(
            InterviewRepository interviewRepository,
            ApplicationRepository applicationRepository,
            RecruiterProfileService recruiterProfileService,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.interviewRepository = interviewRepository;
        this.applicationRepository = applicationRepository;
        this.recruiterProfileService = recruiterProfileService;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public InterviewResponse scheduleInterview(Long recruiterUserId, ScheduleInterviewRequest request) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(recruiterUserId);
        Application application = applicationRepository.findById(request.applicationId())
                .orElseThrow(() -> new ResourceNotFoundException("Application", request.applicationId()));

        if (!application.getJob().getRecruiter().getId().equals(recruiter.getId())) {
            throw new ResourceNotFoundException("Application", request.applicationId());
        }
        if (application.getStatus() == ApplicationStatus.WITHDRAWN
                || application.getStatus() == ApplicationStatus.REJECTED) {
            throw new BusinessException("Cannot schedule interview for withdrawn or rejected application");
        }

        User scheduler = userRepository.findById(recruiterUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", recruiterUserId));

        Interview interview = new Interview(
                application,
                scheduler,
                request.scheduledAt(),
                request.durationMinutes(),
                request.mode(),
                request.meetingLinkOrLocation(),
                request.interviewerNames(),
                request.notes()
        );
        Interview saved = interviewRepository.save(interview);

        application.setStatus(ApplicationStatus.INTERVIEW_SCHEDULED);
        applicationRepository.save(application);

        notificationService.notify(
                application.getCandidate().getUser(),
                NotificationType.INTERVIEW_SCHEDULED,
                "Interview Scheduled: " + application.getJob().getTitle(),
                "Your " + request.mode() + " interview with " + application.getJob().getCompany().getName()
                        + " is scheduled for " + request.scheduledAt(),
                "INTERVIEW",
                saved.getId()
        );

        return InterviewResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> listMyInterviews(UserPrincipal principal) {
        boolean isRecruiter = principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_RECRUITER"));
        List<Interview> interviews = isRecruiter
                ? interviewRepository.findByApplicationJobRecruiterUserIdOrderByScheduledAtAsc(principal.getId())
                : interviewRepository.findByApplicationCandidateUserIdOrderByScheduledAtAsc(principal.getId());
        return interviews.stream().map(InterviewResponse::from).toList();
    }

    @Transactional
    public InterviewResponse updateStatus(Long recruiterUserId, Long interviewId, InterviewStatus status) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(recruiterUserId);
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview", interviewId));
        if (!interview.getApplication().getJob().getRecruiter().getId().equals(recruiter.getId())) {
            throw new ResourceNotFoundException("Interview", interviewId);
        }
        interview.setStatus(status);
        return InterviewResponse.from(interviewRepository.save(interview));
    }
}
