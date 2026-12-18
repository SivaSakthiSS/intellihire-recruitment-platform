package com.intellihire.application.repository;

import com.intellihire.application.entity.RecruiterFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecruiterFeedbackRepository extends JpaRepository<RecruiterFeedback, Long> {
    List<RecruiterFeedback> findByApplicationIdOrderByCreatedAtDesc(Long applicationId);
}
