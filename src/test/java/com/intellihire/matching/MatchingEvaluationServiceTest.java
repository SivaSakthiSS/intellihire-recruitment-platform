package com.intellihire.matching;

import com.intellihire.matching.service.HybridMatchingEngine;
import com.intellihire.matching.service.KeywordBaselineMatcher;
import com.intellihire.matching.service.MatchingEvaluationService;
import com.intellihire.matching.service.TfIdfLuceneSimilarityProvider;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MatchingEvaluationServiceTest {

    @Test
    void runsThreeWayBenchmarkAndComputesMeasuredMetrics() {
        TfIdfLuceneSimilarityProvider tfidf = new TfIdfLuceneSimilarityProvider();
        MatchingEvaluationService service = new MatchingEvaluationService(
                new KeywordBaselineMatcher(),
                tfidf,
                new HybridMatchingEngine(tfidf)
        );

        MatchingEvaluationService.EvaluationReport report = service.runCuratedBenchmark(3);

        report.results().forEach(r -> System.out.printf(
                "BENCHMARK | %s | P@%d=%.4f | R@%d=%.4f | F1=%.4f | NDCG@%d=%.4f | MRR=%.4f | AvgMs=%.4f%n",
                r.algorithm(), r.k(), r.precisionAtK(), r.k(), r.recallAtK(),
                r.f1Score(), r.k(), r.ndcgAtK(), r.mrr(), r.avgProcessingTimeMs()
        ));

        assertThat(report.totalCandidatesEvaluated()).isEqualTo(5);
        assertThat(report.relevantGroundTruthCount()).isEqualTo(3);
        assertThat(report.results()).hasSize(3);

        MatchingEvaluationService.AlgorithmMetrics hybrid = report.results().get(2);
        assertThat(hybrid.algorithm()).contains("Hybrid");
        assertThat(hybrid.precisionAtK()).isEqualTo(1.0);
        assertThat(hybrid.ndcgAtK()).isGreaterThan(0.9);
        assertThat(hybrid.mrr()).isEqualTo(1.0);
        assertThat(hybrid.avgProcessingTimeMs()).isGreaterThanOrEqualTo(0.0);
    }
}
