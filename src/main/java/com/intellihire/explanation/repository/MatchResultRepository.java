package com.intellihire.explanation.repository;

import com.intellihire.explanation.entity.MatchResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MatchResultRepository extends JpaRepository<MatchResult, Long> {
    Optional<MatchResult> findTopByJobIdAndCandidateIdOrderByCreatedAtDesc(Long jobId, Long candidateId);
    Optional<MatchResult> findByApplicationId(Long applicationId);
    List<MatchResult> findByJobIdOrderByOverallScoreDesc(Long jobId);
}
