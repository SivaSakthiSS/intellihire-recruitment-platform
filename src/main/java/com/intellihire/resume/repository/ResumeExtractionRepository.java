package com.intellihire.resume.repository;

import com.intellihire.resume.entity.ResumeExtraction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ResumeExtractionRepository extends JpaRepository<ResumeExtraction, Long> {
    Optional<ResumeExtraction> findByResumeId(Long resumeId);
}
