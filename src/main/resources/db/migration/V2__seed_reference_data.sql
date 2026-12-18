-- Seed core roles and default platform configuration

INSERT INTO roles (name, description) VALUES
    ('ROLE_CANDIDATE', 'Job seeker account with profile, resume, and application capabilities'),
    ('ROLE_RECRUITER', 'Employer account with company, job posting, and applicant pipeline capabilities'),
    ('ROLE_ADMIN', 'Platform administrator with governance, moderation, and audit capabilities');

INSERT INTO platform_settings (setting_key, setting_value, description) VALUES
    ('matching.weight.semantic', '0.30', 'Weight for semantic similarity component (0.00 - 1.00)'),
    ('matching.weight.skill', '0.35', 'Weight for skill coverage component (0.00 - 1.00)'),
    ('matching.weight.experience', '0.15', 'Weight for experience alignment component (0.00 - 1.00)'),
    ('matching.weight.education', '0.10', 'Weight for education alignment component (0.00 - 1.00)'),
    ('matching.weight.project_cert', '0.10', 'Weight for projects and certifications component (0.00 - 1.00)'),
    ('matching.semantic.provider', 'TFIDF_LUCENE', 'Active semantic provider: TFIDF_LUCENE or ONNX_EMBEDDING'),
    ('platform.require_company_verification', 'true', 'Require admin verification before company jobs are published');
