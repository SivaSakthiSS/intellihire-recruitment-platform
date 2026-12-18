package com.intellihire.analytics.service;

import com.intellihire.application.entity.Application;
import com.intellihire.application.entity.ApplicationStatus;
import com.intellihire.application.repository.ApplicationRepository;
import com.intellihire.candidate.repository.CandidateProfileRepository;
import com.intellihire.company.entity.VerificationStatus;
import com.intellihire.company.repository.CompanyRepository;
import com.intellihire.explanation.entity.MatchResult;
import com.intellihire.explanation.repository.MatchResultRepository;
import com.intellihire.interview.repository.InterviewRepository;
import com.intellihire.job.entity.Job;
import com.intellihire.job.entity.JobStatus;
import com.intellihire.job.repository.JobRepository;
import com.intellihire.recruiter.entity.RecruiterProfile;
import com.intellihire.recruiter.service.RecruiterProfileService;
import com.intellihire.user.repository.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {

    private final RecruiterProfileService recruiterProfileService;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final MatchResultRepository matchResultRepository;
    private final InterviewRepository interviewRepository;
    private final UserRepository userRepository;
    private final CandidateProfileRepository candidateRepository;
    private final CompanyRepository companyRepository;

    public AnalyticsService(
            RecruiterProfileService recruiterProfileService,
            JobRepository jobRepository,
            ApplicationRepository applicationRepository,
            MatchResultRepository matchResultRepository,
            InterviewRepository interviewRepository,
            UserRepository userRepository,
            CandidateProfileRepository candidateRepository,
            CompanyRepository companyRepository
    ) {
        this.recruiterProfileService = recruiterProfileService;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.matchResultRepository = matchResultRepository;
        this.interviewRepository = interviewRepository;
        this.userRepository = userRepository;
        this.candidateRepository = candidateRepository;
        this.companyRepository = companyRepository;
    }

    public record RecruiterAnalyticsResponse(
            long totalJobs,
            long publishedJobs,
            long totalApplications,
            long totalInterviews,
            double averageMatchScore,
            Map<ApplicationStatus, Long> pipelineBreakdown
    ) {
    }

    public record AdminOverviewResponse(
            long totalUsers,
            long totalCandidates,
            long totalCompanies,
            long pendingCompanies,
            long totalJobs,
            long publishedJobs,
            long totalApplications
    ) {
    }

    @Transactional(readOnly = true)
    public RecruiterAnalyticsResponse getRecruiterAnalytics(Long recruiterUserId) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(recruiterUserId);
        List<Job> jobs = jobRepository.findByRecruiterIdOrderByCreatedAtDesc(recruiter.getId(), Pageable.unpaged()).getContent();

        long publishedCount = jobs.stream().filter(j -> j.getStatus() == JobStatus.PUBLISHED).count();
        Map<ApplicationStatus, Long> pipeline = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus s : ApplicationStatus.values()) {
            pipeline.put(s, 0L);
        }

        long totalApps = 0;
        double scoreSum = 0.0;
        long scoredCount = 0;

        for (Job job : jobs) {
            List<Application> apps = applicationRepository.findByJobId(job.getId());
            totalApps += apps.size();
            for (Application app : apps) {
                pipeline.merge(app.getStatus(), 1L, Long::sum);
                MatchResult mr = matchResultRepository.findByApplicationId(app.getId()).orElse(null);
                if (mr != null) {
                    scoreSum += mr.getOverallScore().doubleValue();
                    scoredCount++;
                }
            }
        }

        long totalInterviews = interviewRepository.findByApplicationJobRecruiterUserIdOrderByScheduledAtAsc(recruiterUserId).size();
        double avgScore = scoredCount > 0 ? Math.round((scoreSum / scoredCount) * 100.0) / 100.0 : 0.0;

        return new RecruiterAnalyticsResponse(
                jobs.size(),
                publishedCount,
                totalApps,
                totalInterviews,
                avgScore,
                pipeline
        );
    }

    @Transactional(readOnly = true)
    public String exportRecruiterReportCsv(Long recruiterUserId) {
        RecruiterProfile recruiter = recruiterProfileService.getOrCreateProfileEntity(recruiterUserId);
        List<Job> jobs = jobRepository.findByRecruiterIdOrderByCreatedAtDesc(recruiter.getId(), Pageable.unpaged()).getContent();

        StringBuilder csv = new StringBuilder("JobId,JobTitle,ApplicationId,CandidateName,Status,OverallScore,SkillScore,SemanticScore,AppliedAt\n");
        for (Job job : jobs) {
            for (Application app : applicationRepository.findByJobId(job.getId())) {
                MatchResult mr = matchResultRepository.findByApplicationId(app.getId()).orElse(null);
                csv.append(job.getId()).append(',')
                        .append(escapeCsv(job.getTitle())).append(',')
                        .append(app.getId()).append(',')
                        .append(escapeCsv(app.getCandidate().getUser().getFullName())).append(',')
                        .append(app.getStatus()).append(',')
                        .append(mr != null ? mr.getOverallScore() : "").append(',')
                        .append(mr != null ? mr.getSkillScore() : "").append(',')
                        .append(mr != null ? mr.getSemanticScore() : "").append(',')
                        .append(app.getAppliedAt()).append('\n');
            }
        }
        return csv.toString();
    }

    @Transactional(readOnly = true)
    public AdminOverviewResponse getAdminOverview() {
        long totalUsers = userRepository.count();
        long totalCandidates = candidateRepository.count();
        long totalCompanies = companyRepository.count();
        long pendingCompanies = companyRepository.findByVerificationStatus(VerificationStatus.PENDING, Pageable.unpaged()).getTotalElements();
        List<Job> allJobs = jobRepository.findAll();
        long publishedJobs = allJobs.stream().filter(j -> j.getStatus() == JobStatus.PUBLISHED).count();
        long totalApplications = applicationRepository.count();

        return new AdminOverviewResponse(
                totalUsers,
                totalCandidates,
                totalCompanies,
                pendingCompanies,
                allJobs.size(),
                publishedJobs,
                totalApplications
        );
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        String cleaned = value.replace("\"", "\"\"");
        return "\"" + cleaned + "\"";
    }
}
