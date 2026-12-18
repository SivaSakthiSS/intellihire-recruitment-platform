package com.intellihire.interview.repository;

import com.intellihire.interview.entity.Interview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {
    List<Interview> findByApplicationCandidateUserIdOrderByScheduledAtAsc(Long userId);
    List<Interview> findByApplicationJobRecruiterUserIdOrderByScheduledAtAsc(Long userId);
}
