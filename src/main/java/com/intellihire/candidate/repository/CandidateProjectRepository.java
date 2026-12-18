package com.intellihire.candidate.repository;

import com.intellihire.candidate.entity.CandidateProject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CandidateProjectRepository extends JpaRepository<CandidateProject, Long> {
    Optional<CandidateProject> findByIdAndCandidateId(Long id, Long candidateId);
}
