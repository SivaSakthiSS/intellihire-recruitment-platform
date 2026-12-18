package com.intellihire.resume.repository;

import com.intellihire.resume.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {
    List<Resume> findByCandidateIdOrderByVersionNumberDesc(Long candidateId);
    Optional<Resume> findByIdAndCandidateId(Long id, Long candidateId);
    Optional<Resume> findByCandidateIdAndActiveTrue(Long candidateId);
}
