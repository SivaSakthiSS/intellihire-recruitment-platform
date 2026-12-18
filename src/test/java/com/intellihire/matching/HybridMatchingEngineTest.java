package com.intellihire.matching;

import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.candidate.entity.ProficiencyLevel;
import com.intellihire.company.entity.Company;
import com.intellihire.job.entity.Job;
import com.intellihire.job.entity.JobSkill;
import com.intellihire.job.entity.SkillRequirementType;
import com.intellihire.matching.dto.AnonymizedCandidateInput;
import com.intellihire.matching.dto.MatchComputationResult;
import com.intellihire.matching.dto.MatchingWeights;
import com.intellihire.matching.service.HybridMatchingEngine;
import com.intellihire.matching.service.TfIdfLuceneSimilarityProvider;
import com.intellihire.recruiter.entity.RecruiterProfile;
import com.intellihire.skill.entity.Skill;
import com.intellihire.user.entity.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class HybridMatchingEngineTest {

    private final HybridMatchingEngine engine = new HybridMatchingEngine(new TfIdfLuceneSimilarityProvider());

    @Test
    void calculatesDeterministicNormalizedScoresAndExplanations() {
        Job job = buildSampleJob();

        AnonymizedCandidateInput strongCandidate = new AnonymizedCandidateInput(
                1L,
                "Java Backend Developer",
                "Built microservices using Java Programming and Spring Boot Framework with MySQL.",
                "3 years experience with Java Programming, Spring Boot Framework, MySQL.",
                new BigDecimal("3.0"),
                EducationLevel.BACHELORS,
                List.of(
                        new AnonymizedCandidateInput.SkillEntry(1L, "Java Programming", ProficiencyLevel.EXPERT, new BigDecimal("3.0")),
                        new AnonymizedCandidateInput.SkillEntry(2L, "Spring Boot Framework", ProficiencyLevel.ADVANCED, new BigDecimal("2.0"))
                ),
                List.of(new AnonymizedCandidateInput.ProjectEntry("IntelliHire", "Java recruitment platform", "Java Programming, Spring Boot Framework")),
                List.of(new AnonymizedCandidateInput.CertificationEntry("Oracle Java Certified", "Oracle"))
        );

        AnonymizedCandidateInput weakCandidate = new AnonymizedCandidateInput(
                2L,
                "Graphic Designer",
                "Focus on branding and typography.",
                "Photoshop and Illustrator",
                BigDecimal.ZERO,
                null,
                List.of(new AnonymizedCandidateInput.SkillEntry(99L, "Photoshop", ProficiencyLevel.EXPERT, new BigDecimal("2.0"))),
                List.of(),
                List.of()
        );

        MatchComputationResult strongResult = engine.evaluate(strongCandidate, job, MatchingWeights.DEFAULT);
        MatchComputationResult weakResult = engine.evaluate(weakCandidate, job, MatchingWeights.DEFAULT);

        assertThat(strongResult.overallScore()).isGreaterThan(weakResult.overallScore());
        assertThat(strongResult.overallScore()).isBetween(0.0, 100.0);
        assertThat(strongResult.matchedRequiredSkills()).containsExactly("Java Programming", "Spring Boot Framework");
        assertThat(strongResult.missingPreferredSkills()).containsExactly("Docker");
        assertThat(weakResult.missingRequiredSkills()).containsExactly("Java Programming", "Spring Boot Framework");
        assertThat(weakResult.educationScore()).isEqualTo(20.0);
        assertThat(strongResult.summaryText()).contains("decision-support estimates");
    }

    @Test
    void protectedAttributesAreExcludedFromScoring() {
        Job job = buildSampleJob();
        AnonymizedCandidateInput inputA = new AnonymizedCandidateInput(
                10L, "Backend Engineer", "Java and Spring Boot developer", "",
                new BigDecimal("2.0"), EducationLevel.BACHELORS,
                List.of(new AnonymizedCandidateInput.SkillEntry(1L, "Java Programming", ProficiencyLevel.ADVANCED, null)),
                List.of(), List.of()
        );
        AnonymizedCandidateInput inputB = new AnonymizedCandidateInput(
                10L, "Backend Engineer", "Java and Spring Boot developer", "",
                new BigDecimal("2.0"), EducationLevel.BACHELORS,
                List.of(new AnonymizedCandidateInput.SkillEntry(1L, "Java Programming", ProficiencyLevel.ADVANCED, null)),
                List.of(), List.of()
        );

        MatchComputationResult r1 = engine.evaluate(inputA, job, MatchingWeights.DEFAULT);
        MatchComputationResult r2 = engine.evaluate(inputB, job, MatchingWeights.DEFAULT);

        assertThat(r1.overallScore()).isEqualTo(r2.overallScore());
    }

    private Job buildSampleJob() {
        Company company = new Company("Acme", "Software", null, "Bengaluru", "Desc");
        RecruiterProfile recruiter = new RecruiterProfile(new User("r@acme.com", "hash", "Recruiter"));
        Job job = new Job(company, recruiter, "Java Backend Engineer",
                "We need a Java Programming and Spring Boot Framework engineer with MySQL knowledge.");
        job.setMinExperienceYears(new BigDecimal("2.0"));
        job.setRequiredEducation(EducationLevel.BACHELORS);

        Skill s1 = mockSkill(1L, "Java Programming");
        Skill s2 = mockSkill(2L, "Spring Boot Framework");
        Skill s3 = mockSkill(3L, "Docker");

        job.getSkills().add(new JobSkill(job, s1, SkillRequirementType.REQUIRED, new BigDecimal("2.0"), BigDecimal.ONE));
        job.getSkills().add(new JobSkill(job, s2, SkillRequirementType.REQUIRED, new BigDecimal("1.0"), BigDecimal.ONE));
        job.getSkills().add(new JobSkill(job, s3, SkillRequirementType.PREFERRED, null, BigDecimal.ONE));
        return job;
    }

    private Skill mockSkill(Long id, String name) {
        Skill skill = mock(Skill.class);
        org.mockito.Mockito.when(skill.getId()).thenReturn(id);
        org.mockito.Mockito.when(skill.getCanonicalName()).thenReturn(name);
        return skill;
    }
}
