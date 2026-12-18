package com.intellihire.matching.service;

import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.job.entity.Job;
import com.intellihire.job.entity.JobSkill;
import com.intellihire.job.entity.SkillRequirementType;
import com.intellihire.matching.dto.AnonymizedCandidateInput;
import com.intellihire.matching.dto.MatchComputationResult;
import com.intellihire.matching.dto.MatchingWeights;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class HybridMatchingEngine {

    public static final String ALGORITHM_VERSION = "HYBRID_V1";
    public static final String DISCLAIMER =
            "Compatibility scores are decision-support estimates based on profile and job alignment, not predictions of employee performance.";

    private final SemanticSimilarityProvider semanticProvider;

    public HybridMatchingEngine(SemanticSimilarityProvider semanticProvider) {
        this.semanticProvider = semanticProvider;
    }

    public MatchComputationResult evaluate(
            AnonymizedCandidateInput candidate,
            Job job,
            MatchingWeights weights
    ) {
        long startNanos = System.nanoTime();
        MatchingWeights effectiveWeights = weights != null ? weights : MatchingWeights.DEFAULT;

        String candidateText = candidate.toCombinedProfessionalText();
        String jobText = buildJobText(job);

        double semanticScore = round2(semanticProvider.computeSimilarity(candidateText, jobText));

        SkillEvaluation skillEval = evaluateSkills(candidate, job);
        double skillScore = round2(skillEval.score());
        double experienceScore = round2(evaluateExperience(candidate.totalExperienceYears(), job));
        double educationScore = round2(evaluateEducation(candidate.highestEducation(), job.getRequiredEducation()));
        double projectCertScore = round2(evaluateProjectsAndCerts(candidate, job));

        double overall = round2(
                effectiveWeights.semantic() * semanticScore
                        + effectiveWeights.skill() * skillScore
                        + effectiveWeights.experience() * experienceScore
                        + effectiveWeights.education() * educationScore
                        + effectiveWeights.projectCert() * projectCertScore
        );

        List<String> positiveReasons = new ArrayList<>();
        List<String> improvementAreas = new ArrayList<>();

        if (!skillEval.matchedRequired().isEmpty()) {
            positiveReasons.add("Matches " + skillEval.matchedRequired().size() + " required skill(s): "
                    + String.join(", ", skillEval.matchedRequired()));
        }
        if (!skillEval.matchedPreferred().isEmpty()) {
            positiveReasons.add("Matches preferred skill(s): " + String.join(", ", skillEval.matchedPreferred()));
        }
        if (experienceScore >= 85.0) {
            positiveReasons.add("Experience aligns well with job requirements (" + experienceScore + "/100)");
        } else if (experienceScore < 70.0) {
            improvementAreas.add("Experience is below the target minimum of " + job.getMinExperienceYears() + " year(s)");
        }

        if (educationScore >= 90.0 && job.getRequiredEducation() != null) {
            positiveReasons.add("Meets or exceeds required education (" + job.getRequiredEducation() + ")");
        } else if (educationScore < 80.0 && job.getRequiredEducation() != null) {
            improvementAreas.add("Target education requirement is " + job.getRequiredEducation());
        }

        if (!skillEval.missingRequired().isEmpty()) {
            improvementAreas.add("Missing required skill(s): " + String.join(", ", skillEval.missingRequired()));
        }
        if (!skillEval.missingPreferred().isEmpty()) {
            improvementAreas.add("Optional preferred skill(s) not listed: " + String.join(", ", skillEval.missingPreferred()));
        }
        if (semanticScore >= 60.0) {
            positiveReasons.add("Strong domain terminology alignment (" + semanticScore + "% via " + semanticProvider.providerName() + ")");
        } else {
            improvementAreas.add("Resume/profile summary has limited contextual overlap with the job description");
        }

        String summary = String.format(
                "Overall compatibility: %.2f/100 (Skills: %.1f, Semantic: %.1f, Experience: %.1f, Education: %.1f, Projects/Certs: %.1f). %s",
                overall, skillScore, semanticScore, experienceScore, educationScore, projectCertScore, DISCLAIMER
        );

        long elapsedMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);

        return new MatchComputationResult(
                overall,
                semanticScore,
                skillScore,
                experienceScore,
                educationScore,
                projectCertScore,
                ALGORITHM_VERSION + ":" + semanticProvider.providerName(),
                effectiveWeights,
                elapsedMs,
                skillEval.matchedRequired(),
                skillEval.matchedPreferred(),
                skillEval.missingRequired(),
                skillEval.missingPreferred(),
                positiveReasons,
                improvementAreas,
                summary
        );
    }

    private record SkillEvaluation(
            double score,
            List<String> matchedRequired,
            List<String> matchedPreferred,
            List<String> missingRequired,
            List<String> missingPreferred
    ) {
    }

    private SkillEvaluation evaluateSkills(AnonymizedCandidateInput candidate, Job job) {
        List<JobSkill> jobSkills = job.getSkills();
        if (jobSkills == null || jobSkills.isEmpty()) {
            return new SkillEvaluation(50.0, List.of(), List.of(), List.of(), List.of());
        }

        Map<Long, AnonymizedCandidateInput.SkillEntry> candidateBySkillId = new HashMap<>();
        for (AnonymizedCandidateInput.SkillEntry entry : candidate.skills()) {
            candidateBySkillId.put(entry.skillId(), entry);
        }

        List<String> matchedReq = new ArrayList<>();
        List<String> matchedPref = new ArrayList<>();
        List<String> missingReq = new ArrayList<>();
        List<String> missingPref = new ArrayList<>();

        double totalWeight = 0.0;
        double earnedWeight = 0.0;

        for (JobSkill js : jobSkills) {
            boolean isRequired = js.getRequirementType() == SkillRequirementType.REQUIRED;
            double baseWeight = (isRequired ? 2.0 : 1.0) * js.getWeight().doubleValue();
            totalWeight += baseWeight;

            AnonymizedCandidateInput.SkillEntry match = candidateBySkillId.get(js.getSkill().getId());
            String skillName = js.getSkill().getCanonicalName();
            if (match != null) {
                double proficiencyFactor = match.proficiencyLevel() != null
                        ? Math.max(0.75, match.proficiencyLevel().getFactor())
                        : 0.85;
                earnedWeight += baseWeight * proficiencyFactor;
                if (isRequired) matchedReq.add(skillName);
                else matchedPref.add(skillName);
            } else {
                if (isRequired) missingReq.add(skillName);
                else missingPref.add(skillName);
            }
        }

        double score = totalWeight > 0.0 ? (earnedWeight / totalWeight) * 100.0 : 0.0;
        return new SkillEvaluation(clamp100(score), matchedReq, matchedPref, missingReq, missingPref);
    }

    private double evaluateExperience(BigDecimal candidateYears, Job job) {
        double cand = candidateYears != null ? candidateYears.doubleValue() : 0.0;
        double min = job.getMinExperienceYears() != null ? job.getMinExperienceYears().doubleValue() : 0.0;
        Double max = job.getMaxExperienceYears() != null ? job.getMaxExperienceYears().doubleValue() : null;

        if (min <= 0.0 && max == null) {
            return 100.0;
        }
        if (cand < min) {
            return min > 0.0 ? clamp100((cand / min) * 100.0) : 100.0;
        }
        if (max != null && cand > max) {
            double excess = cand - max;
            return clamp100(Math.max(75.0, 100.0 - excess * 5.0));
        }
        return 100.0;
    }

    private double evaluateEducation(EducationLevel candidateEdu, EducationLevel requiredEdu) {
        if (requiredEdu == null) {
            return 100.0;
        }
        if (candidateEdu == null) {
            return 20.0;
        }
        int diff = candidateEdu.getRank() - requiredEdu.getRank();
        if (diff >= 0) return 100.0;
        if (diff == -1) return 70.0;
        return 40.0;
    }

    private double evaluateProjectsAndCerts(AnonymizedCandidateInput candidate, Job job) {
        boolean hasProjects = !candidate.projects().isEmpty();
        boolean hasCerts = !candidate.certifications().isEmpty();
        if (!hasProjects && !hasCerts) {
            return 0.0;
        }

        double projectPoints = 0.0;
        if (hasProjects) {
            Set<String> jobSkillNames = new HashSet<>();
            for (JobSkill js : job.getSkills()) {
                jobSkillNames.add(js.getSkill().getCanonicalName().toLowerCase(Locale.ROOT));
            }
            String projectCorpus = candidate.projects().stream()
                    .map(p -> (p.title() + " " + p.techStack() + " " + p.description()).toLowerCase(Locale.ROOT))
                    .reduce("", (a, b) -> a + " " + b);

            long relevantHits = jobSkillNames.stream().filter(projectCorpus::contains).count();
            projectPoints = jobSkillNames.isEmpty()
                    ? 45.0
                    : Math.min(70.0, 25.0 + (relevantHits * 45.0 / Math.max(1, jobSkillNames.size())));
        }

        double certPoints = hasCerts ? Math.min(30.0, candidate.certifications().size() * 15.0) : 0.0;
        return clamp100(projectPoints + certPoints);
    }

    private String buildJobText(Job job) {
        StringBuilder sb = new StringBuilder();
        if (job.getTitle() != null) sb.append(job.getTitle()).append(' ');
        if (job.getDescription() != null) sb.append(job.getDescription()).append(' ');
        if (job.getResponsibilities() != null) sb.append(job.getResponsibilities()).append(' ');
        for (JobSkill js : job.getSkills()) {
            sb.append(js.getSkill().getCanonicalName()).append(' ');
        }
        return sb.toString().trim();
    }

    private double clamp100(double value) {
        return Math.max(0.0, Math.min(100.0, value));
    }

    private double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
