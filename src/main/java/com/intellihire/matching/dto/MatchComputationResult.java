package com.intellihire.matching.dto;

import java.util.List;

public record MatchComputationResult(
        double overallScore,
        double semanticScore,
        double skillScore,
        double experienceScore,
        double educationScore,
        double projectCertScore,
        String algorithmVersion,
        MatchingWeights weights,
        long processingTimeMs,
        List<String> matchedRequiredSkills,
        List<String> matchedPreferredSkills,
        List<String> missingRequiredSkills,
        List<String> missingPreferredSkills,
        List<String> positiveReasons,
        List<String> improvementAreas,
        String summaryText
) {
}
