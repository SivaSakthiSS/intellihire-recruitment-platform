# IntelliHire — Explainable AI-Powered Recruitment & Candidate Matching Platform

IntelliHire is a Java 21 / Spring Boot 3 modular monolithic web application that connects job seekers, recruiters, and platform administrators with a transparent, explainable, and fairness-aware candidate-job matching engine.

## Key Features
- **Three Independently Secured Roles (`CANDIDATE`, `RECRUITER`, `ADMIN`):** Stateless JWT access tokens + SHA-256 hashed refresh token rotation, BCrypt (`strength = 12`), and server-side `@PreAuthorize` enforcement.
- **Resume Processing (Java NLP):** Secure PDF/DOCX upload with MIME + magic-byte validation, private non-webroot storage, Apache PDFBox 3 & Apache POI text extraction, Apache OpenNLP tokenization, skill taxonomy & synonym matching, and candidate extraction review.
- **Explainable Hybrid Matching Engine:**
  - Weighted 5-component score (0–100): `0.30` Semantic Similarity (Apache Lucene TF-IDF Cosine, with optional replaceable ONNX Runtime Java adapter) + `0.35` Skill Coverage + `0.15` Experience Alignment + `0.10` Education Alignment + `0.10` Projects & Certifications.
  - Persists `match_results` and `match_explanations` (matched/missing required & preferred skills, positive reasons, improvement areas).
  - **Counterfactual "What-If" Simulator:** Demonstrates how adding genuinely missing job skills affects compatibility without guaranteeing hiring.
- **End-to-End Recruitment Pipeline:** Duplicate-safe job applications (`UNIQUE(job_id, candidate_id)`), ranked applicant lists, 2–4 candidate side-by-side comparison, internal evaluation feedback, interview scheduling, in-app notifications, and CSV report export.
- **Responsible AI & Governance:** Excludes protected characteristics via `AnonymizedCandidateInput`, perturbation-based fairness evaluation, full audit logs, company verification, job moderation, skill taxonomy management, and GDPR-style data export & soft-delete.

## Technology Stack
- **Backend:** Java 21, Spring Boot 3.4.3, Spring MVC, Spring Security, Spring Data JPA, Hibernate, Bean Validation, SpringDoc OpenAPI
- **Database:** MySQL 8.0 + Flyway migrations (`V1__init_schema.sql`, `V2__seed_reference_data.sql`, `V3__seed_skill_taxonomy.sql`)
- **AI / NLP (Java):** Apache PDFBox 3.0.4, Apache POI 5.4.0, Apache OpenNLP 2.5.3, Apache Lucene 9.12.1, optional ONNX Runtime Java 1.20.0 (`-Ponnx` profile)
- **Frontend:** HTML5, CSS3 design system, Bootstrap 5, Vanilla ES6 JS (Fetch API with auto-refresh), Chart.js
- **Testing:** JUnit 5, Mockito, Spring Boot Test, MockMvc, H2 (MySQL compatibility mode)

## Prerequisites
- JDK 21+
- Maven 3.9+ (or cached Maven Wrapper)
- MySQL 8.0+

## Setup & Running Locally
1. **Configure Environment Variables:** Copy `.env.example` to `.env` (or export in your shell) and set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and a 256-bit base64 `JWT_SECRET`.
2. **Create MySQL Database:** Ensure MySQL 8 is running (`createDatabaseIfNotExist=true` is included in the default JDBC URL). Flyway automatically applies `V1`–`V3` migrations on startup.
3. **Run the Application:**
   ```bash
   mvn spring-boot:run
   ```
   To seed clearly labeled demo accounts on an empty database (`admin.demo@intellihire.local`, `recruiter.demo@intellihire.local`, `candidate.demo@intellihire.local` with password `DemoPass123`):
   ```bash
   mvn spring-boot:run -Dspring-boot.run.arguments="--intellihire.seed.enabled=true"
   ```
4. **Access the Application:**
   - Web UI: `http://localhost:8080/`
   - Swagger UI / OpenAPI: `http://localhost:8080/swagger-ui.html`
   - Health Check: `http://localhost:8080/api/v1/health`

## Running Tests & Packaging
```bash
mvn clean test package
```
All integration tests run against an isolated H2 MySQL-mode test profile (`application-test.yml`).

## Architecture & Documentation
- [Phase 1 Architecture & ER Diagram](docs/PHASE1_ARCHITECTURE.md)
- [Development Checklist](docs/CHECKLIST.md)
- [Matching Engine Evaluation Report](docs/EVALUATION_REPORT.md)
