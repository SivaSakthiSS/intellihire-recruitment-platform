package com.intellihire.candidate.repository;

import com.intellihire.candidate.entity.CandidateCertification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CandidateCertificationRepository extends JpaRepository<CandidateCertification, Long> {
    Optional<CandidateCertification> findByIdAndCandidateId(Long id, Long candidateId);
}
