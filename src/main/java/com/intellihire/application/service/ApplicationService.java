package com.intellihire.application.service;

import com.intellihire.application.dto.*;
import com.intellihire.application.entity.Application;
import com.intellihire.application.entity.ApplicationStatus;
import com.intellihire.application.entity.RecruiterFeedback;
import com.intellihire.application.repository.ApplicationRepository;
import com.intellihire.application.repository.RecruiterFeedbackRepository;
import com.intellihire.candidate.entity.CandidateProfile;
import com.intellihire.candidate.service.CandidateProfileService;
import com.intellihire.common.PageResponse;
import com.intellihire.exception.BusinessException;
import com.intellihire.exception.ResourceNotFoundException;
import com.intellihire.explanation.entity.MatchResult;
import com.intellihire.explanation.repository.MatchResultRepository;
import com.intellihire.job.entity.Job;
import com.intellihire.job.entity.JobStatus;
import com.intellihire.job.repository.JobRepository;
import com.intellihire.matching.dto.MatchResultResponse;
import com.intellihire.matching.service.MatchingService;
import com.intellihire.notification.entity.NotificationType;
import com.intellihire.notification.service.NotificationService;
import com.intellihire.recruiter.entity.RecruiterProfile;
import com.intellihire.recruiter.service.RecruiterProfileService;
import com.intellihire.resume.entity.Resume;
import com.intellihire.resume.repository.ResumeRepository;
import com.intellihire.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.List;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final CandidateProfileService candidateProfileService;
    private final RecruiterProfileService recruiterProfileService;
    private final ResumeRepository resumeRepository;
    private final MatchingService matchingService;
    private final MatchResultRepository matchResultRepository;
    private final RecruiterFeedbackRepository feedbackRepository;
    private final NotificationService notificationService;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            JobRepository jobRepository,
            CandidateProfileService candidateProfileService,
            RecruiterProfileService recruiterProfileService,
            ResumeRepository resumeRepository,
            MatchingService matchingService,
            MatchResultRepository matchResultRepository,
            RecruiterFeedbackRepository feedbackRepository,
            NotificationService notificationService
    ) {
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.candidateProfileService = candidateProfileService;
        this.recruiterProfileService = recruiterProfileService;
        this.resumeRepository = resumeRepository;
        this.matchingService = matchingService;
        this.matchResultRepository = matchResultRepository;
        this.feedbackRepository = feedbackRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public ApplicationResponse applyToJob(Long candidateUserId, Long jobId, ApplyJobRequest request) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job", jobId));
        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new BusinessException("Applications are only accepted for published jobs");
        }

        CandidateProfile candidate = candidateProfileService.getOrCreateProfileEntity(candidateUserId);
        if (applicationRepository.existsByJobIdAndCandidateId(job.getId(), candidate.getId())) {
            throw new BusinessException("You have already applied for this job", HttpStatus.CONFLICT);
        }

        Resume resume = resolveResume(candidate.getId(), request != null ? request.resumeId() : null);
        String coverNote = request != null && StringUtils.hasText(request.coverNote())
                ? request.coverNote().trim()
                : null;

        Application saved = applicationRepository.save(new Application(job, candidate, resume, coverNote));
        MatchResult matchResult = matchingService.computeAndPersistForApplication(job, candidate, saved.getId());
        return toResponse(saved, matchingService.toResponse(matchResult));
    }

    @Transactional(readOnly = true)
    public PageResponse<ApplicationResponse> listMyApplications(Long candidateUserId, Pageable pageable) {
        CandidateProfile candidate = candidateProfileService.getOrCreateProfileEntity(candidateUserId);
        Page<ApplicationResponse> page = applicationRepository
                .findByCandidateIdOrderByAppliedAtDesc(candidate.getId(), pageable)
                .map(app -> toResponse(app, loadMatch(app.getId())));
        return PageResponse.from(page);
    }

    @Transactional
    public ApplicationResponse withdrawApplication(Long candidateUserId, Long applicationId) {
        CandidateProfile candidate = candidateProfileService.getOrCreateProfileEntity(candidateUserId);
        Application app = applicationRepository.findByIdAndCandidateId(applicationId, candidate.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application", applicationId));

        if (app.getStatus() == ApplicationStatus.WITHDRAWN) {
            throw new BusinessException("Application is already withdrawn");
        }
        if (app.getStatus() == ApplicationStatus.OFFERED || app.getStatus() == ApplicationStatus.REJECTED) {
            throw new BusinessException("Cannot withdraw a finalized application");
        }
        app.setStatus(ApplicationStatus.WITHDRAWN);
        return toResponse(applicationRepository.save(app), loadMatch(app.getId()));
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getApplication(Long applicationId, UserPrincipal principal) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application", applicationId));

        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin) {
            boolean isOwnerCandidate = app.getCandidate().getUser().getId().equals(principal.getId());
            boolean isOwnerRecruiter = app.getJob().getRecruiter().getUser().getId().equals(principal.getId());
            if (!isOwnerCandidate && !isOwnerRecruiter) {
                throw new BusinessException("You do not have permission to view this application", HttpStatus.FORBIDDEN);
            }
        }
        return toResponse(app, loadMatch(app.getId()));
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> listApplicantsForJob(
            Long recruiterUserId,
            Long jobId,
            ApplicationStatus statusFilter
    ) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(recruiterUserId);
        Job job = jobRepository.findByIdAndRecruiterId(jobId, recruiter.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Job", jobId));

        List<Application> apps = statusFilter != null
                ? applicationRepository.findByJobIdAndStatus(job.getId(), statusFilter)
                : applicationRepository.findByJobId(job.getId());

        return apps.stream()
                .map(app -> toResponse(app, loadMatch(app.getId())))
                .sorted(Comparator.comparingDouble(
                        (ApplicationResponse ar) -> ar.matchResult() != null ? ar.matchResult().overallScore() : 0.0
                ).reversed())
                .toList();
    }

    @Transactional
    public ApplicationResponse updateApplicationStatus(
            Long recruiterUserId,
            Long applicationId,
            ApplicationStatus targetStatus
    ) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(recruiterUserId);
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application", applicationId));

        if (!app.getJob().getRecruiter().getId().equals(recruiter.getId())) {
            throw new ResourceNotFoundException("Application", applicationId);
        }
        if (app.getStatus() == ApplicationStatus.WITHDRAWN) {
            throw new BusinessException("Cannot update a withdrawn application");
        }
        if (targetStatus == ApplicationStatus.WITHDRAWN || targetStatus == ApplicationStatus.APPLIED) {
            throw new BusinessException("Invalid recruiter status transition to " + targetStatus);
        }
        app.setStatus(targetStatus);
        Application saved = applicationRepository.save(app);

        notificationService.notify(
                app.getCandidate().getUser(),
                NotificationType.APPLICATION_STATUS_CHANGED,
                "Application Status Updated: " + app.getJob().getTitle(),
                "Your application status at " + app.getJob().getCompany().getName() + " is now " + targetStatus,
                "APPLICATION",
                app.getId()
        );
        return toResponse(saved, loadMatch(saved.getId()));
    }

    @Transactional(readOnly = true)
    public CandidateComparisonResponse compareApplicants(
            Long recruiterUserId,
            Long jobId,
            List<Long> applicationIds
    ) {
        if (applicationIds == null || applicationIds.size() < 2 || applicationIds.size() > 4) {
            throw new BusinessException("Select between 2 and 4 applications to compare");
        }
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(recruiterUserId);
        Job job = jobRepository.findByIdAndRecruiterId(jobId, recruiter.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Job", jobId));

        List<CandidateComparisonResponse.ComparedCandidate> compared = applicationIds.stream()
                .distinct()
                .map(appId -> {
                    Application app = applicationRepository.findById(appId)
                            .orElseThrow(() -> new ResourceNotFoundException("Application", appId));
                    if (!app.getJob().getId().equals(job.getId())) {
                        throw new BusinessException("All compared applications must belong to job " + jobId);
                    }
                    MatchResultResponse mr = loadMatch(app.getId());
                    return new CandidateComparisonResponse.ComparedCandidate(
                            app.getId(),
                            app.getCandidate().getId(),
                            app.getCandidate().getUser().getFullName(),
                            app.getStatus(),
                            app.getCandidate().getTotalExperienceYears(),
                            app.getCandidate().getHighestEducation(),
                            mr != null ? mr.overallScore() : 0.0,
                            mr != null ? mr.skillScore() : 0.0,
                            mr != null ? mr.semanticScore() : 0.0,
                            mr != null ? mr.experienceScore() : 0.0,
                            mr != null ? mr.educationScore() : 0.0,
                            mr != null ? mr.projectCertScore() : 0.0,
                            mr != null ? mr.matchedRequiredSkills() : List.of(),
                            mr != null ? mr.missingRequiredSkills() : List.of()
                    );
                })
                .toList();

        return new CandidateComparisonResponse(job.getId(), job.getTitle(), compared);
    }

    @Transactional
    public FeedbackResponse addFeedback(Long recruiterUserId, Long applicationId, CreateFeedbackRequest request) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(recruiterUserId);
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application", applicationId));
        if (!app.getJob().getRecruiter().getId().equals(recruiter.getId())) {
            throw new ResourceNotFoundException("Application", applicationId);
        }
        RecruiterFeedback feedback = new RecruiterFeedback(
                app,
                recruiter,
                request.rating(),
                request.recommendation(),
                request.overrideReason(),
                request.internalNotes()
        );
        return FeedbackResponse.from(feedbackRepository.save(feedback));
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> listFeedback(Long recruiterUserId, Long applicationId) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(recruiterUserId);
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application", applicationId));
        if (!app.getJob().getRecruiter().getId().equals(recruiter.getId())) {
            throw new ResourceNotFoundException("Application", applicationId);
        }
        return feedbackRepository.findByApplicationIdOrderByCreatedAtDesc(applicationId)
                .stream()
                .map(FeedbackResponse::from)
                .toList();
    }

    private Resume resolveResume(Long candidateId, Long requestedResumeId) {
        if (requestedResumeId != null) {
            return resumeRepository.findByIdAndCandidateId(requestedResumeId, candidateId)
                    .orElseThrow(() -> new ResourceNotFoundException("Resume", requestedResumeId));
        }
        return resumeRepository.findByCandidateIdAndActiveTrue(candidateId).orElse(null);
    }

    private MatchResultResponse loadMatch(Long applicationId) {
        return matchResultRepository.findByApplicationId(applicationId)
                .map(matchingService::toResponse)
                .orElse(null);
    }

    private ApplicationResponse toResponse(Application app, MatchResultResponse match) {
        return new ApplicationResponse(
                app.getId(),
                app.getJob().getId(),
                app.getJob().getTitle(),
                app.getJob().getCompany().getName(),
                app.getCandidate().getId(),
                app.getCandidate().getUser().getFullName(),
                app.getCandidate().getHeadline(),
                app.getResume() != null ? app.getResume().getId() : null,
                app.getStatus(),
                app.getCoverNote(),
                app.getAppliedAt(),
                app.getUpdatedAt(),
                match
        );
    }
}
