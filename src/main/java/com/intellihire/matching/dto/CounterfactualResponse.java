package com.intellihire.matching.dto;

import java.util.List;

public record CounterfactualResponse(
        Long jobId,
        double currentOverallScore,
        double projectedOverallScore,
        double overallDelta,
        double currentSkillScore,
        double projectedSkillScore,
        List<String> simulatedSkillsAdded,
        List<String> remainingMissingRequiredSkills,
        String disclaimer
) {
}
