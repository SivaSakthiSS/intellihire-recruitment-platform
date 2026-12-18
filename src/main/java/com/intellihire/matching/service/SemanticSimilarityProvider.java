package com.intellihire.matching.service;

public interface SemanticSimilarityProvider {

    /**
     * Computes semantic similarity between candidate professional text and job description text,
     * normalized to [0.0, 100.0].
     */
    double computeSimilarity(String candidateText, String jobText);

    String providerName();
}
