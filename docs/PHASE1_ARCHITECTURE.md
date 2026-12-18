# IntelliHire — Phase 1: Product & Architecture Specification

**Project:** IntelliHire — Explainable AI-Powered Intelligent Recruitment and Candidate Matching Platform  
**Stack:** Java 21, Spring Boot 3.x, Spring Security (JWT), Spring Data JPA, MySQL 8, Flyway, Apache PDFBox, Apache POI, Apache OpenNLP, Apache Lucene, ONNX Runtime Java (optional adapter), HTML5/CSS3/JS, Bootstrap 5, Chart.js  
**Architecture Style:** Modular Monolith

---

## 1. Product Requirements Document (PRD)

### 1.1 Vision & Problem Statement
Traditional Applicant Tracking Systems (ATS) rely on opaque keyword filters that reject qualified candidates due to terminology mismatches (e.g., "Spring Boot" vs. "Spring Boot Framework") and provide no explanation to recruiters or candidates. Conversely, black-box AI tools introduce bias and lack auditability.

**IntelliHire** solves this by combining:
1. **Deterministic & Explainable Hybrid Matching:** Combines skill-taxonomy matching, experience/education/project alignment, and semantic similarity (TF-IDF + Cosine baseline, optional ONNX sentence embeddings).
2. **Full Transparency:** Every compatibility score is decomposed into sub-scores, matched/missing skills, human-readable reasons, and counterfactual "what-if" skill gap analysis.
3. **Human-in-the-Loop & Responsible AI:** AI assists recruiters with ranked shortlists and evidence; humans make all hiring decisions. Protected personal attributes are strictly excluded from scoring inputs.

### 1.2 Target Personas
- **Candidate (Job Seeker):** Builds a structured profile, uploads PDF/DOCX resumes, verifies/corrects extracted skills, discovers jobs, inspects compatibility explanations & skill gaps, applies, and tracks interviews.
- **Recruiter (Hiring Manager / Talent Acquisition):** Manages company profile, publishes moderated job postings, reviews ranked applicants, compares candidates side-by-side, records internal evaluation notes, schedules interviews, and exports permitted reports.
- **Administrator (Platform Governance):** Verifies companies, moderates jobs, maintains the skill taxonomy and synonym mappings, configures matching weights, monitors audit logs, and reviews fairness evaluation reports.

### 1.3 Scope Boundaries
- **In Scope:** Full-stack recruitment workflows, resume parsing (PDF/DOCX), Java-based NLP/Lucene matching engine, explainability & counterfactual simulation, fairness/bias checks, evaluation harness (Keyword vs. TF-IDF vs. Hybrid), RBAC security, audit logging, OpenAPI docs.
- **Out of Scope (Non-Goals):** Automated candidate rejection by AI, paid third-party LLM APIs as core dependencies, video conferencing hosting (external meeting links are supported), automated background checks or payroll.

---

## 2. Functional & Non-Functional Requirements

### 2.1 Functional Requirements (FR)
- **FR-01 Authentication & RBAC:** Registration, login, JWT access + refresh token rotation, logout/revocation, role-based access (`CANDIDATE`, `RECRUITER`, `ADMIN`), account suspension/restoration, and account deletion/data export requests.
- **FR-02 Candidate Profile & Resume Management:** Profile CRUD (summary, education, experience, skills with proficiency, projects, certifications), PDF/DOCX upload, text extraction, structured entity extraction, extraction review/correction UI, resume versioning, and completeness score.
- **FR-03 Company & Job Management:** Company profile & verification workflow; job creation, skill tagging (required vs. preferred), experience/education requirements, lifecycle states (`DRAFT`, `PENDING_REVIEW`, `PUBLISHED`, `PAUSED`, `CLOSED`), search/filter/pagination.
- **FR-04 Hybrid Matching & Explainability:** Automated & on-demand matching, weighted 5-component score (0–100), stored `match_results` and `match_explanations`, missing-skill identification, and counterfactual score simulation.
- **FR-05 Applications & Pipeline:** One-click apply with duplicate prevention (`UNIQUE(job_id, candidate_id)`), status transitions (`APPLIED`, `UNDER_REVIEW`, `SHORTLISTED`, `INTERVIEW_SCHEDULED`, `OFFERED`, `REJECTED`, `WITHDRAWN`), recruiter evaluation notes, and candidate comparison.
- **FR-06 Interviews & Notifications:** Interview scheduling (date/time, mode, link/location, interviewer), in-app notifications for status changes and interviews.
- **FR-07 Administration & Responsible AI:** Skill taxonomy & synonym CRUD, configurable matching weights, audit log viewer, fairness evaluation reports (perturbation/sensitivity checks on protected attributes), and research benchmark runner.

### 2.2 Non-Functional Requirements (NFR)
- **NFR-01 Security:** BCrypt password hashing (cost >= 10), stateless JWT (15-min access, 7-day refresh), server-side `@PreAuthorize` on all protected endpoints, file upload MIME/magic-byte/size validation (max 5 MB), private non-webroot resume storage, rate limiting on auth/upload endpoints, CORS allowlist, no PII/secrets in logs.
- **NFR-02 Performance:** Matching computation < 500 ms per candidate-job pair (TF-IDF/Lucene mode); paginated list endpoints (default page size 20, max 100); indexed foreign keys and search columns.
- **NFR-03 Reliability & Data Integrity:** Flyway versioned migrations, ACID `@Transactional` boundaries on applications, matching persistence, and audit logs; centralized `@RestControllerAdvice` error handling.
- **NFR-04 Maintainability & Testability:** Modular monolith with clean package boundaries, constructor injection, DTO isolation (no JPA entities leaked in REST responses), JUnit 5 + Mockito + MockMvc + integration test suite.
- **NFR-05 Accessibility & UX:** WCAG AA contrast, responsive mobile/tablet/desktop layouts, explicit loading/empty/error states, clear AI decision-support disclaimers.

---

## 3. Detailed User Workflows

### 3.1 Candidate Workflow
1. Register (`POST /api/v1/auth/register`) -> Login (`POST /api/v1/auth/login`).
2. Complete profile details (summary, education, experience, projects, certifications).
3. Upload PDF or DOCX resume -> System validates file type/size/content -> Extracts raw text (PDFBox/POI) -> Extracts skills/education/experience (OpenNLP + Skill Taxonomy).
4. Review extracted fields in UI -> Correct/confirm -> Persist to `candidate_skills` and profile tables.
5. Browse/filter published jobs -> Open job details -> View real-time compatibility score, breakdown, missing skills, and counterfactual "what-if" simulation.
6. Submit application -> Track status timeline -> Receive interview schedules & notifications.

### 3.2 Recruiter Workflow
1. Register as Recruiter -> Complete company profile (awaiting Admin verification if required by platform setting).
2. Create job posting -> Enter description -> System suggests extracted skills/requirements -> Recruiter refines required vs. preferred skills -> Publish job.
3. Candidates apply -> Matching engine computes and stores `match_results` and `match_explanations`.
4. View ranked applicants for a job -> Filter/sort by score, experience, or status -> Inspect score breakdown and resume.
5. Select 2–4 candidates for side-by-side comparison -> Shortlist -> Add internal evaluation notes -> Schedule interview -> Update application status -> Export CSV/JSON summary report.

### 3.3 Administrator Workflow
1. Login as Admin -> View platform KPIs (users, jobs, applications, recent audit events).
2. Verify newly registered companies -> Moderate flagged/pending job postings.
3. Manage skill taxonomy (canonical skills, categories, synonyms) -> Tune matching weights (`platform_settings`).
4. Inspect audit logs -> Run/view fairness evaluation reports -> Suspend/restore non-compliant accounts.

---

## 4. System Architecture

```
+-----------------------------------------------------------------------+
|                        CLIENT TIER (Browser)                          |
|  HTML5 + CSS3 Design System + Bootstrap 5 Grid + Vanilla ES6 + Chart.js|
|  Fetch API Client (JWT Bearer + Auto Refresh Interceptor)             |
+-----------------------------------+-----------------------------------+
                                    | HTTPS / REST JSON
                                    v
+-----------------------------------------------------------------------+
|                   SPRING BOOT 3.x MODULAR MONOLITH                    |
|                                                                       |
|  [Security Filter Chain: CORS -> RateLimit -> JwtAuthFilter -> RBAC]  |
|                                                                       |
|  +------------------+  +------------------+  +---------------------+  |
|  |   auth / user    |  | candidate/resume |  | recruiter / company |  |
|  +------------------+  +--------+---------+  +----------+----------+  |
|                                 |                       |             |
|  +------------------------------v-----------------------v----------+  |
|  |                    job / skill / application                    |  |
|  +------------------------------+----------------------------------+  |
|                                 |                                     |
|  +------------------------------v----------------------------------+  |
|  |              MATCHING & EXPLANATION ENGINE (Java)               |  |
|  |  - PDFBox / POI Extractor      - OpenNLP + Skill Taxonomy       |  |
|  |  - Lucene TF-IDF Cosine        - Optional ONNX Embedding Adapter|  |
|  |  - Weighted Scorer + Counterfactuals + Fairness/Eval Harness    |  |
|  +------------------------------+----------------------------------+  |
|                                 |                                     |
|  +------------------------------v----------------------------------+  |
|  |         interview / notification / analytics / audit / admin    |  |
|  +------------------------------+----------------------------------+  |
+---------------------------------+-------------------------------------+
                                  | Spring Data JPA / Hibernate + Flyway
                    +-------------v-------------+     +-----------------+
                    |        MySQL 8.0          |     | Private Storage |
                    |  (Relational + Indexes)   |     | (Resumes / ONNX)|
                    +---------------------------+     +-----------------+
```

---

## 5. Package & Module Structure

```
com.intellihire
├── config              # SecurityConfig, OpenApiConfig, AsyncConfig, StorageProperties, MatchingProperties
├── security            # JwtTokenProvider, JwtAuthenticationFilter, UserPrincipal, RateLimitFilter
├── common              # ApiResponse, PageResponse, BaseEntity, FileStorageService, enums
├── exception           # GlobalExceptionHandler, ResourceNotFoundException, BusinessException, FileValidationException
├── authentication      # AuthController, AuthService, RefreshTokenRepository, Login/Register DTOs
├── user                # User, Role, UserRepository, UserService, AccountController
├── candidate           # CandidateProfile, Education, Experience, Project, Certification, CandidateController/Service
├── recruiter           # RecruiterProfile, RecruiterController/Service
├── company             # Company, CompanyController/Service, verification workflow
├── resume              # Resume, ResumeExtraction, PdfBox/Poi extractors, ResumeParserService, ResumeController
├── skill               # Skill, SkillSynonym, SkillTaxonomyService, SkillController
├── job                 # Job, JobSkill, JobRequirementExtractor, JobController/Service
├── matching            # HybridMatchingEngine, KeywordMatcher, TfIdfLuceneMatcher, OnnxSemanticAdapter, EvaluationService
├── explanation         # MatchResult, MatchExplanation, CounterfactualService, ExplanationController
├── application         # Application, ApplicationService, ApplicationController
├── interview           # Interview, InterviewService, InterviewController
├── notification        # Notification, NotificationService, NotificationController
├── analytics           # RecruiterAnalyticsService, AdminAnalyticsService, ReportExportService
├── administration      # AdminController, PlatformSetting, ModerationService
└── audit               # AuditLog, AuditService, FairnessReport, FairnessEvaluationService
```

Inside each domain module:
- `controller/` (HTTP routing, request validation, DTO mapping only)
- `service/` (business logic, `@Transactional` boundaries)
- `repository/` (Spring Data JPA interfaces)
- `entity/` (JPA entities)
- `dto/` (immutable Java `record` types for requests/responses)
- `mapper/` (clean explicit mapper components)

---

## 6. Database ER Diagram & Schema Design

```mermaid
erDiagram
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : assigned_to
    users ||--o{ refresh_tokens : owns
    users ||--o| candidate_profiles : has
    users ||--o| recruiter_profiles : has
    companies ||--o{ recruiter_profiles : employs
    companies ||--o{ jobs : posts

    candidate_profiles ||--o{ resumes : uploads
    resumes ||--o| resume_extractions : produces
    candidate_profiles ||--o{ candidate_skills : possesses
    skills ||--o{ candidate_skills : referenced_by
    skills ||--o{ skill_synonyms : has
    candidate_profiles ||--o{ candidate_projects : builds
    candidate_profiles ||--o{ candidate_certifications : earns

    jobs ||--o{ job_skills : requires
    skills ||--o{ job_skills : referenced_by
    jobs ||--o{ applications : receives
    candidate_profiles ||--o{ applications : submits

    applications ||--o| match_results : evaluated_by
    match_results ||--o| match_explanations : detailed_by
    applications ||--o{ interviews : schedules
    applications ||--o{ recruiter_feedback : receives

    users ||--o{ notifications : receives
    users ||--o{ audit_logs : triggers
```

### Core Tables (24 Tables)
1. `users` (`id`, `email` UNIQUE, `password_hash`, `full_name`, `status`, `email_verified`, `deleted_at`, `created_at`, `updated_at`)
2. `roles` (`id`, `name` UNIQUE: `ROLE_CANDIDATE`, `ROLE_RECRUITER`, `ROLE_ADMIN`)
3. `user_roles` (`user_id`, `role_id` PK)
4. `refresh_tokens` (`id`, `user_id`, `token_hash` UNIQUE, `expires_at`, `revoked`, `created_at`)
5. `companies` (`id`, `name`, `industry`, `website`, `location`, `description`, `verification_status`, `verified_by`, `verified_at`, `created_at`, `updated_at`)
6. `recruiter_profiles` (`id`, `user_id` UNIQUE, `company_id`, `job_title`, `phone`, `created_at`, `updated_at`)
7. `candidate_profiles` (`id`, `user_id` UNIQUE, `headline`, `summary`, `total_experience_years`, `highest_education`, `location`, `linkedin_url`, `github_url`, `completeness_score`, `created_at`, `updated_at`)
8. `resumes` (`id`, `candidate_id`, `file_name`, `stored_path`, `mime_type`, `file_size_bytes`, `sha256_hash`, `version_number`, `is_active`, `parse_status`, `created_at`, `updated_at`)
9. `resume_extractions` (`id`, `resume_id` UNIQUE, `raw_text`, `extracted_json`, `corrected_json`, `is_verified_by_candidate`, `created_at`, `updated_at`)
10. `skills` (`id`, `canonical_name` UNIQUE, `category`, `description`, `is_active`, `created_at`, `updated_at`)
11. `skill_synonyms` (`id`, `skill_id`, `synonym` UNIQUE, `created_at`)
12. `candidate_skills` (`id`, `candidate_id`, `skill_id`, `proficiency_level`, `years_of_experience`, `source`, `confidence`, `created_at`, `updated_at`, UNIQUE(`candidate_id`, `skill_id`))
13. `candidate_projects` (`id`, `candidate_id`, `title`, `description`, `tech_stack`, `project_url`, `start_date`, `end_date`, `created_at`, `updated_at`)
14. `candidate_certifications` (`id`, `candidate_id`, `name`, `issuing_org`, `issue_date`, `expiry_date`, `credential_id`, `created_at`, `updated_at`)
15. `jobs` (`id`, `company_id`, `recruiter_id`, `title`, `description`, `responsibilities`, `category`, `employment_type`, `location`, `remote_allowed`, `min_experience_years`, `max_experience_years`, `required_education`, `salary_min`, `salary_max`, `currency`, `status`, `moderation_note`, `published_at`, `closes_at`, `created_at`, `updated_at`)
16. `job_skills` (`id`, `job_id`, `skill_id`, `requirement_type` [`REQUIRED`, `PREFERRED`], `min_years`, `weight`, UNIQUE(`job_id`, `skill_id`))
17. `applications` (`id`, `job_id`, `candidate_id`, `resume_id`, `status`, `cover_note`, `applied_at`, `updated_at`, UNIQUE(`job_id`, `candidate_id`))
18. `match_results` (`id`, `job_id`, `candidate_id`, `application_id`, `overall_score`, `semantic_score`, `skill_score`, `experience_score`, `education_score`, `project_cert_score`, `algorithm_version`, `weights_snapshot_json`, `processing_time_ms`, `created_at`, `updated_at`)
19. `match_explanations` (`id`, `match_result_id` UNIQUE, `matched_required_skills_json`, `matched_preferred_skills_json`, `missing_required_skills_json`, `missing_preferred_skills_json`, `positive_reasons_json`, `improvement_areas_json`, `summary_text`, `created_at`)
20. `interviews` (`id`, `application_id`, `scheduled_by`, `scheduled_at`, `duration_minutes`, `mode`, `meeting_link_or_location`, `interviewer_names`, `status`, `notes`, `created_at`, `updated_at`)
21. `recruiter_feedback` (`id`, `application_id`, `recruiter_id`, `rating`, `recommendation`, `override_reason`, `internal_notes`, `created_at`, `updated_at`)
22. `notifications` (`id`, `user_id`, `type`, `title`, `message`, `reference_type`, `reference_id`, `is_read`, `created_at`)
23. `audit_logs` (`id`, `actor_user_id`, `action`, `entity_type`, `entity_id`, `details_json`, `ip_address`, `created_at`)
24. `fairness_reports` (`id`, `generated_by`, `scope`, `sample_size`, `perturbation_pass_rate`, `max_score_drift`, `findings_json`, `created_at`)
25. `platform_settings` (`setting_key` PK, `setting_value`, `description`, `updated_by`, `updated_at`)

---

## 7. Matching Engine Design (Main Research Contribution)

### 7.1 Pipeline Overview
1. **Sanitized Input (`AnonymizedCandidateProfile`):** Strips name, email, phone, photo, gender, age, and street address before entering any scoring component.
2. **Stage 1 — Document Extraction:** Apache PDFBox (PDF) & Apache POI (DOCX) with strict MIME + magic-byte + size validation.
3. **Stage 2 — NLP & Taxonomy Extraction:** Apache OpenNLP sentence splitter & tokenizer + dictionary/regex matcher against `skills` and `skill_synonyms` (case-insensitive, boundary-aware, preserving canonical mapping without conflating distinct technologies).
4. **Stage 3 — Job Requirement Extraction:** Parses job description text to suggest required/preferred skills, experience range, and education level for recruiter confirmation.
5. **Stage 4 — Hybrid Weighted Scoring (Normalized 0–100):**
   $$\text{FinalScore} = 0.30 \cdot S_{\text{semantic}} + 0.35 \cdot S_{\text{skill}} + 0.15 \cdot S_{\text{exp}} + 0.10 \cdot S_{\text{edu}} + 0.10 \cdot S_{\text{projCert}}$$
   - **$S_{\text{semantic}}$ (0.30):** Default `TfIdfLuceneSimilarityProvider` using Apache Lucene `StandardAnalyzer` + term-vector cosine similarity between sanitized resume/profile text and job description. Pluggable `SemanticSimilarityProvider` interface allows swapping in `OnnxEmbeddingSimilarityProvider` (e.g., `all-MiniLM-L6-v2` ONNX, Apache-2.0) when model weights are configured.
   - **$S_{\text{skill}}$ (0.35):** Weighted coverage of `REQUIRED` (weight 2.0) and `PREFERRED` (weight 1.0) skills, incorporating canonical synonym resolution and proficiency multiplier.
   - **$S_{\text{exp}}$ (0.15):** Piecewise linear alignment against `[min_experience_years, max_experience_years]`.
   - **$S_{\text{edu}}$ (0.10):** Ordinal level comparison (`HIGH_SCHOOL` < `DIPLOMA` < `BACHELORS` < `MASTERS` < `PHD`) against `required_education`.
   - **$S_{\text{projCert}}$ (0.10):** Relevance of candidate projects (tech-stack overlap with job skills) and active certifications.
6. **Stage 5 — Explainability & Counterfactuals:**
   - Stores matched/missing required & preferred skills, positive reasons, and improvement suggestions.
   - Counterfactual endpoint (`POST /api/v1/matching/counterfactual`) simulates adding selected missing skills in-memory and reports exact score deltas with a clear disclaimer.
7. **Stage 6 — Research Evaluation Harness:**
   - Benchmarks (1) Basic Keyword Matching, (2) TF-IDF Cosine Baseline, and (3) Proposed Hybrid Engine on manually labeled resume-job pairs using `Precision@K`, `Recall@K`, `F1`, `NDCG@K`, `MRR`, and `avgProcessingTimeMs`.

---

## 8. REST API Contract Plan (v1)

All responses use a consistent envelope: `ApiResponse<T>` (`success`, `message`, `data`, `timestamp`) or `PageResponse<T>` for paginated collections, with RFC-7807 / structured validation errors.

- **Auth (`/api/v1/auth`):** `POST /register`, `POST /login`, `POST /refresh`, `POST /logout`
- **Candidate (`/api/v1/candidates`):** `GET /me`, `PUT /me`, `POST /me/resumes`, `GET /me/resumes`, `GET /me/resumes/{id}/extraction`, `PUT /me/resumes/{id}/extraction`, `GET /me/applications`, `POST /me/export`, `DELETE /me`
- **Recruiter & Company (`/api/v1/recruiter`):** `GET/PUT /company`, `POST/PUT /jobs`, `PATCH /jobs/{id}/status`, `GET /jobs/{id}/applicants`, `GET /jobs/{id}/compare`, `POST /applications/{id}/feedback`, `PATCH /applications/{id}/status`, `POST /interviews`, `GET /analytics`, `GET /reports/export`
- **Public / Shared Jobs (`/api/v1/jobs`):** `GET /` (filtered/paginated), `GET /{id}`
- **Applications & Interviews (`/api/v1/applications`, `/api/v1/interviews`):** `POST /jobs/{id}/applications`, `GET /applications/{id}`, `PATCH /applications/{id}/withdraw`, `GET /interviews`
- **Matching (`/api/v1/matching`):** `POST /jobs/{jobId}/candidates/{candidateId}`, `GET /results/{matchId}`, `GET /jobs/{jobId}/ranked-candidates`, `POST /counterfactual`
- **Notifications (`/api/v1/notifications`):** `GET /`, `PATCH /{id}/read`, `PATCH /read-all`
- **Admin (`/api/v1/admin`):** `GET /dashboard`, `GET /users`, `PATCH /users/{id}/status`, `PATCH /companies/{id}/verify`, `PATCH /jobs/{id}/moderate`, `CRUD /skills`, `GET/PUT /settings`, `GET /audit-logs`, `POST/GET /fairness-reports`, `POST /evaluation/run`

---

## 9. UI Design System & Screen Plan

### 9.1 Design System Tokens
- **Palette:** Deep Navy (`#0F172A`, `#1E293B`), Dark Forest Green (`#064E3B`), Teal Primary Accent (`#0D9488`, hover `#0F766E`), Surfaces (`#FFFFFF`, `#F8FAFC`, `#F1F5F9`), Borders (`#E2E8F0`), Semantic (`#16A34A` success, `#D97706` warning, `#DC2626` danger).
- **Typography:** `Inter` / system sans-serif UI font, `JetBrains Mono` for scores/IDs.
- **Components:** Top navbar / collapsible role sidebar, KPI stat cards, score breakdown progress bars, skill chips (matched green, missing amber/red, preferred teal), comparison matrix table, modal dialogs, toast notifications, loading skeletons, empty states.

### 9.2 Screens by Role
- **Public:** Landing (`index.html`), Features, How It Works, Login, Register, 403 Access Denied, 404 Not Found.
- **Candidate:** Dashboard, Profile Editor, Resume Manager & Extraction Review, Job Discovery, Job Details + Match Explanation + Counterfactual Simulator, My Applications, Interview Schedule, Notifications, Account Settings.
- **Recruiter:** Dashboard (Chart.js pipeline charts), Company Profile, Job Management, Create/Edit Job, Applicants & Ranked List, Candidate Profile & Resume Viewer, Side-by-Side Candidate Comparison, Pipeline & Interview Scheduler, Reports Export.
- **Admin:** Dashboard, User Management, Company Verification, Job Moderation, Skill Taxonomy & Synonyms, Audit Logs, Fairness Reports & Evaluation Runner, Platform Settings.

---

## 10. Development Roadmap & Phase Acceptance Checklist

- **Phase 1:** Product & Architecture Specification *(Current)*
- **Phase 2:** Spring Boot Foundation, MySQL, Flyway Initial Schema, Global Exception Handling
- **Phase 3:** Authentication, JWT + Refresh Tokens, RBAC Security
- **Phase 4:** Candidate, Recruiter & Company Profiles + Initial Frontend Shell
- **Phase 5:** Resume Upload, PDFBox/POI Extraction, OpenNLP + Taxonomy Review
- **Phase 6:** Job Management, Requirement Extraction, Job Discovery
- **Phase 7:** Hybrid Matching Engine (Keyword, TF-IDF Lucene, Weighted Scorer, ONNX Adapter, Explainability, Counterfactuals)
- **Phase 8:** Application Workflow & Recruiter Applicant Views
- **Phase 9:** Candidate Ranking, Comparison, Shortlisting, Interviews, Notifications, Feedback
- **Phase 10:** Analytics, Fairness Evaluation, Audit Logs, Research Benchmark
- **Phase 11:** Complete Production-Quality Frontend & Accessibility Polish
- **Phase 12:** Full Test Suite, Security Audit, Sample Data, Final Documentation & Report
