package com.intellihire.audit.repository;

import com.intellihire.audit.entity.FairnessReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FairnessReportRepository extends JpaRepository<FairnessReport, Long> {
    List<FairnessReport> findAllByOrderByCreatedAtDesc();
}
