package com.intellihire.explanation.repository;

import com.intellihire.explanation.entity.MatchExplanation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchExplanationRepository extends JpaRepository<MatchExplanation, Long> {
}
