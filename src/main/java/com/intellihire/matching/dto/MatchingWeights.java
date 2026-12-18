package com.intellihire.matching.dto;

import com.intellihire.exception.BusinessException;

public record MatchingWeights(
        double semantic,
        double skill,
        double experience,
        double education,
        double projectCert
) {
    public static final MatchingWeights DEFAULT = new MatchingWeights(0.30, 0.35, 0.15, 0.10, 0.10);

    public MatchingWeights {
        double sum = semantic + skill + experience + education + projectCert;
        if (Math.abs(sum - 1.0) > 0.01) {
            throw new BusinessException("Matching weights must sum to 1.00 (current sum: " + sum + ")");
        }
    }
}
