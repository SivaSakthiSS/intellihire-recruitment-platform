package com.intellihire.candidate.entity;

public enum ProficiencyLevel {
    BEGINNER(0.6),
    INTERMEDIATE(0.8),
    ADVANCED(0.95),
    EXPERT(1.0);

    private final double factor;

    ProficiencyLevel(double factor) {
        this.factor = factor;
    }

    public double getFactor() {
        return factor;
    }
}
