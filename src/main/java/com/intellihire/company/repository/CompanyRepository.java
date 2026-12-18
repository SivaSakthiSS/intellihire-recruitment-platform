package com.intellihire.company.repository;

import com.intellihire.company.entity.Company;
import com.intellihire.company.entity.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    Page<Company> findByVerificationStatus(VerificationStatus status, Pageable pageable);
}
