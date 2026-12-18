package com.intellihire.candidate.entity;

public enum EducationLevel {
    HIGH_SCHOOL(1),
    DIPLOMA(2),
    BACHELORS(3),
    MASTERS(4),
    PHD(5);

    private final int rank;

    EducationLevel(int rank) {
        this.rank = rank;
    }

    public int getRank() {
        return rank;
    }
}
