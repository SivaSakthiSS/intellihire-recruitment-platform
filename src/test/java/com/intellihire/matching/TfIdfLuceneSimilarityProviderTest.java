package com.intellihire.matching;

import com.intellihire.matching.service.TfIdfLuceneSimilarityProvider;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TfIdfLuceneSimilarityProviderTest {

    private final TfIdfLuceneSimilarityProvider provider = new TfIdfLuceneSimilarityProvider();

    @Test
    void scoresRelatedTextsHigherThanUnrelatedTexts() {
        String jobText = "Senior Java Backend Engineer with Spring Boot, Hibernate, MySQL, and RESTful Web Services.";
        String alignedCandidate = "Java developer experienced in Spring Boot, MySQL relational databases, and REST APIs.";
        String unrelatedCandidate = "Graphic designer skilled in Adobe Photoshop, illustration, and video editing.";

        double alignedScore = provider.computeSimilarity(alignedCandidate, jobText);
        double unrelatedScore = provider.computeSimilarity(unrelatedCandidate, jobText);

        assertThat(alignedScore).isGreaterThan(unrelatedScore);
        assertThat(alignedScore).isBetween(0.0, 100.0);
        assertThat(provider.computeSimilarity("", jobText)).isZero();
    }
}
