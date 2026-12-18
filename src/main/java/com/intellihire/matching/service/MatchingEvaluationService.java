package com.intellihire.matching.service;

import com.intellihire.candidate.entity.EducationLevel;
import com.intellihire.candidate.entity.ProficiencyLevel;
import com.intellihire.company.entity.Company;
import com.intellihire.job.entity.Job;
import com.intellihire.job.entity.JobSkill;
import com.intellihire.job.entity.SkillRequirementType;
import com.intellihire.matching.dto.AnonymizedCandidateInput;
import com.intellihire.matching.dto.MatchingWeights;
import com.intellihire.recruiter.entity.RecruiterProfile;
import com.intellihire.skill.entity.Skill;
import com.intellihire.user.entity.User;
import org.springframework.stereotype.Service;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Stage 6 Research Evaluation Harness comparing:
 * 1. Basic Keyword Matching
 * 2. TF-IDF + Cosine Similarity (Apache Lucene)
 * 3. Proposed Hybrid Matching Engine
 *
 * Computes Precision@K, Recall@K, F1-score, NDCG@K, MRR, and average processing time on labeled test pairs.
 */
@Service
public class MatchingEvaluationService {

    private final KeywordBaselineMatcher keywordMatcher;
    private final TfIdfLuceneSimilarityProvider tfidfProvider;
    private final HybridMatchingEngine hybridEngine;

    public MatchingEvaluationService(
            KeywordBaselineMatcher keywordMatcher,
            TfIdfLuceneSimilarityProvider tfidfProvider,
            HybridMatchingEngine hybridEngine
    ) {
        this.keywordMatcher = keywordMatcher;
        this.tfidfProvider = tfidfProvider;
        this.hybridEngine = hybridEngine;
    }

    public record AlgorithmMetrics(
            String algorithm,
            int k,
            double precisionAtK,
            double recallAtK,
            double f1Score,
            double ndcgAtK,
            double mrr,
            double avgProcessingTimeMs
    ) {
    }

    public record EvaluationReport(
            int totalCandidatesEvaluated,
            int relevantGroundTruthCount,
            int k,
            List<AlgorithmMetrics> results
    ) {
    }

    private record LabeledCandidate(AnonymizedCandidateInput candidate, int relevanceGrade) {
    }

    private record ScoredCandidate(double score, int relevanceGrade, long nanos) {
    }

    public EvaluationReport runCuratedBenchmark(int k) {
        int effectiveK = Math.max(1, Math.min(k, 5));
        Job targetJob = buildBenchmarkJob();
        List<LabeledCandidate> dataset = buildLabeledDataset();
        int totalRelevant = (int) dataset.stream().filter(c -> c.relevanceGrade() > 0).count();

        AlgorithmMetrics keywordMetrics = evaluateApproach("1. Basic Keyword Matching", effectiveK, totalRelevant,
                dataset.stream().map(lc -> {
                    long t0 = System.nanoTime();
                    double score = keywordMatcher.score(lc.candidate(), targetJob);
                    return new ScoredCandidate(score, lc.relevanceGrade(), System.nanoTime() - t0);
                }).toList());

        AlgorithmMetrics tfidfMetrics = evaluateApproach("2. TF-IDF Cosine (Lucene)", effectiveK, totalRelevant,
                dataset.stream().map(lc -> {
                    long t0 = System.nanoTime();
                    double score = tfidfProvider.computeSimilarity(
                            lc.candidate().toCombinedProfessionalText(),
                            targetJob.getTitle() + " " + targetJob.getDescription()
                    );
                    return new ScoredCandidate(score, lc.relevanceGrade(), System.nanoTime() - t0);
                }).toList());

        AlgorithmMetrics hybridMetrics = evaluateApproach("3. Proposed Hybrid Engine", effectiveK, totalRelevant,
                dataset.stream().map(lc -> {
                    long t0 = System.nanoTime();
                    double score = hybridEngine.evaluate(lc.candidate(), targetJob, MatchingWeights.DEFAULT).overallScore();
                    return new ScoredCandidate(score, lc.relevanceGrade(), System.nanoTime() - t0);
                }).toList());

        return new EvaluationReport(
                dataset.size(),
                totalRelevant,
                effectiveK,
                List.of(keywordMetrics, tfidfMetrics, hybridMetrics)
        );
    }

    private AlgorithmMetrics evaluateApproach(
            String name,
            int k,
            int totalRelevant,
            List<ScoredCandidate> scored
    ) {
        List<ScoredCandidate> ranked = scored.stream()
                .sorted(Comparator.comparingDouble(ScoredCandidate::score).reversed())
                .toList();

        int topK = Math.min(k, ranked.size());
        int hitsAtK = 0;
        double dcg = 0.0;
        double mrr = 0.0;

        for (int i = 0; i < ranked.size(); i++) {
            int rel = ranked.get(i).relevanceGrade();
            if (rel > 0 && mrr == 0.0) {
                mrr = 1.0 / (i + 1);
            }
            if (i < topK) {
                if (rel > 0) hitsAtK++;
                dcg += (Math.pow(2, rel) - 1.0) / (Math.log(i + 2) / Math.log(2));
            }
        }

        List<Integer> idealGrades = ranked.stream()
                .map(ScoredCandidate::relevanceGrade)
                .sorted(Comparator.reverseOrder())
                .toList();
        double idcg = 0.0;
        for (int i = 0; i < topK; i++) {
            int rel = idealGrades.get(i);
            idcg += (Math.pow(2, rel) - 1.0) / (Math.log(i + 2) / Math.log(2));
        }

        double precision = topK > 0 ? (double) hitsAtK / topK : 0.0;
        double recall = totalRelevant > 0 ? (double) hitsAtK / totalRelevant : 0.0;
        double f1 = (precision + recall) > 0.0 ? (2 * precision * recall) / (precision + recall) : 0.0;
        double ndcg = idcg > 0.0 ? dcg / idcg : 0.0;
        double avgMs = ranked.stream().mapToLong(ScoredCandidate::nanos).average().orElse(0.0) / 1_000_000.0;

        return new AlgorithmMetrics(
                name,
                k,
                round4(precision),
                round4(recall),
                round4(f1),
                round4(ndcg),
                round4(mrr),
                round4(avgMs)
        );
    }

    private Job buildBenchmarkJob() {
        Company company = new Company("BenchCorp", "Software", null, "Bengaluru", "Enterprise");
        RecruiterProfile recruiter = new RecruiterProfile(new User("bench@corp.com", "h", "Bench"));
        Job job = new Job(company, recruiter, "Java Spring Boot Backend Engineer",
                "Develop RESTful Web Services with Java Programming, Spring Boot Framework, Hibernate ORM, and MySQL. "
                        + "Requires Bachelor's degree and 2+ years experience.");
        job.setMinExperienceYears(new BigDecimal("2.0"));
        job.setRequiredEducation(EducationLevel.BACHELORS);

        job.getSkills().add(new JobSkill(job, skillWithId(1L, "Java Programming"), SkillRequirementType.REQUIRED, null, BigDecimal.ONE));
        job.getSkills().add(new JobSkill(job, skillWithId(2L, "Spring Boot Framework"), SkillRequirementType.REQUIRED, null, BigDecimal.ONE));
        job.getSkills().add(new JobSkill(job, skillWithId(3L, "MySQL"), SkillRequirementType.REQUIRED, null, BigDecimal.ONE));
        job.getSkills().add(new JobSkill(job, skillWithId(4L, "Docker"), SkillRequirementType.PREFERRED, null, BigDecimal.ONE));
        return job;
    }

    private List<LabeledCandidate> buildLabeledDataset() {
        List<LabeledCandidate> list = new ArrayList<>();
        // Grade 2 (Highly relevant)
        list.add(new LabeledCandidate(new AnonymizedCandidateInput(
                1L, "Senior Java Backend Engineer",
                "Built Spring Boot microservices backed by MySQL and Docker.",
                "3.5 years experience with Java Programming, Spring Boot Framework, MySQL, Docker.",
                new BigDecimal("3.5"), EducationLevel.BACHELORS,
                List.of(
                        new AnonymizedCandidateInput.SkillEntry(1L, "Java Programming", ProficiencyLevel.EXPERT, new BigDecimal("3.5")),
                        new AnonymizedCandidateInput.SkillEntry(2L, "Spring Boot Framework", ProficiencyLevel.ADVANCED, new BigDecimal("3.0")),
                        new AnonymizedCandidateInput.SkillEntry(3L, "MySQL", ProficiencyLevel.ADVANCED, new BigDecimal("3.0")),
                        new AnonymizedCandidateInput.SkillEntry(4L, "Docker", ProficiencyLevel.INTERMEDIATE, new BigDecimal("1.0"))
                ),
                List.of(new AnonymizedCandidateInput.ProjectEntry("Payment API", "RESTful microservices", "Java Programming, Spring Boot Framework, MySQL")),
                List.of(new AnonymizedCandidateInput.CertificationEntry("Oracle Java Certified", "Oracle"))
        ), 2));

        // Grade 2 (Relevant, strong experience & skills)
        list.add(new LabeledCandidate(new AnonymizedCandidateInput(
                2L, "Java Software Developer",
                "Backend API developer focusing on Java and relational databases.",
                "2.5 years experience building REST APIs with Java Programming, Spring Boot Framework, MySQL.",
                new BigDecimal("2.5"), EducationLevel.MASTERS,
                List.of(
                        new AnonymizedCandidateInput.SkillEntry(1L, "Java Programming", ProficiencyLevel.ADVANCED, new BigDecimal("2.5")),
                        new AnonymizedCandidateInput.SkillEntry(2L, "Spring Boot Framework", ProficiencyLevel.ADVANCED, new BigDecimal("2.0")),
                        new AnonymizedCandidateInput.SkillEntry(3L, "MySQL", ProficiencyLevel.INTERMEDIATE, new BigDecimal("2.0"))
                ),
                List.of(new AnonymizedCandidateInput.ProjectEntry("Inventory Service", "Order service", "Java Programming, MySQL")),
                List.of()
        ), 2));

        // Grade 1 (Partially relevant)
        list.add(new LabeledCandidate(new AnonymizedCandidateInput(
                3L, "Junior Java Intern",
                "Computer Science graduate familiar with Java and SQL.",
                "6 months internship in Java Programming.",
                new BigDecimal("0.5"), EducationLevel.BACHELORS,
                List.of(new AnonymizedCandidateInput.SkillEntry(1L, "Java Programming", ProficiencyLevel.BEGINNER, new BigDecimal("0.5"))),
                List.of(), List.of()
        ), 1));

        // Grade 0 (Irrelevant - Frontend / Design)
        list.add(new LabeledCandidate(new AnonymizedCandidateInput(
                4L, "UI/UX Designer",
                "Visual design, Figma prototypes, and brand identity.",
                "4 years in Figma, Photoshop, and CSS3.",
                new BigDecimal("4.0"), EducationLevel.BACHELORS,
                List.of(new AnonymizedCandidateInput.SkillEntry(99L, "CSS3", ProficiencyLevel.EXPERT, new BigDecimal("4.0"))),
                List.of(), List.of()
        ), 0));

        // Grade 0 (Irrelevant - Keyword-stuffed unrelated text)
        list.add(new LabeledCandidate(new AnonymizedCandidateInput(
                5L, "Digital Marketing Specialist",
                "SEO, content strategy, and campaign analytics.",
                "Managed social media campaigns and email marketing.",
                new BigDecimal("3.0"), EducationLevel.BACHELORS,
                List.of(new AnonymizedCandidateInput.SkillEntry(98L, "SEO", ProficiencyLevel.ADVANCED, new BigDecimal("3.0"))),
                List.of(), List.of()
        ), 0));

        return list;
    }

    private Skill skillWithId(Long id, String name) {
        Skill skill = new Skill(name, "Technical", null);
        try {
            Field f = Skill.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(skill, id);
        } catch (ReflectiveOperationException ignored) {
        }
        return skill;
    }

    private double round4(double val) {
        return BigDecimal.valueOf(val).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }
}
