-- V1__Initial_schema.sql
-- AutoApply AI - Initial Database Schema

-- ============================================================
-- USERS TABLE
-- ============================================================
CREATE TABLE IF NOT EXISTS users (
    id                  BIGSERIAL PRIMARY KEY,
    name                VARCHAR(100) NOT NULL,
    email               VARCHAR(255) NOT NULL UNIQUE,
    password            VARCHAR(255) NOT NULL,
    resume_url          VARCHAR(500),
    resume_text         TEXT,
    skills              TEXT,
    experience          TEXT,
    job_titles          TEXT,
    technologies        TEXT,
    years_of_experience INTEGER,
    phone_number        VARCHAR(20),
    location            VARCHAR(200),
    linkedin_url        VARCHAR(500),
    github_url          VARCHAR(500),
    portfolio_url       VARCHAR(500),
    role                VARCHAR(20) NOT NULL DEFAULT 'USER',
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    email_verified      BOOLEAN NOT NULL DEFAULT FALSE,
    auto_apply_enabled  BOOLEAN NOT NULL DEFAULT FALSE,
    daily_apply_limit   INTEGER NOT NULL DEFAULT 10,
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_role CHECK (role IN ('USER', 'ADMIN'))
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_is_active ON users(is_active);

-- ============================================================
-- JOBS TABLE
-- ============================================================
CREATE TABLE IF NOT EXISTS jobs (
    id                    BIGSERIAL PRIMARY KEY,
    title                 VARCHAR(300) NOT NULL,
    company               VARCHAR(200) NOT NULL,
    description           TEXT,
    required_skills       TEXT,
    job_url               VARCHAR(1000) NOT NULL UNIQUE,
    source                VARCHAR(50) NOT NULL DEFAULT 'MANUAL',
    location              VARCHAR(200),
    salary_range          VARCHAR(100),
    experience_required   VARCHAR(100),
    employment_type       VARCHAR(50),
    is_remote             BOOLEAN NOT NULL DEFAULT FALSE,
    company_logo_url      VARCHAR(500),
    application_form_type VARCHAR(50),
    posted_date           TIMESTAMP,
    expiry_date           TIMESTAMP,
    is_active             BOOLEAN NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_source CHECK (source IN ('LINKEDIN', 'INDEED', 'NAUKRI', 'GLASSDOOR', 'COMPANY_CAREER', 'MANUAL'))
);

CREATE INDEX idx_jobs_source ON jobs(source);
CREATE INDEX idx_jobs_is_active ON jobs(is_active);
CREATE INDEX idx_jobs_posted_date ON jobs(posted_date DESC);
CREATE INDEX idx_jobs_title ON jobs(title);
CREATE INDEX idx_jobs_company ON jobs(company);

-- Full text search index
CREATE INDEX idx_jobs_fts ON jobs USING gin(
    to_tsvector('english', coalesce(title,'') || ' ' || coalesce(description,'') || ' ' || coalesce(required_skills,''))
);

-- ============================================================
-- APPLICATIONS TABLE
-- ============================================================
CREATE TABLE IF NOT EXISTS applications (
    id                   BIGSERIAL PRIMARY KEY,
    user_id              BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    job_id               BIGINT NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
    match_score          DECIMAL(5,2),
    status               VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    applied_date         TIMESTAMP,
    cover_letter         TEXT,
    optimized_resume_url VARCHAR(500),
    notes                TEXT,
    interview_date       TIMESTAMP,
    auto_applied         BOOLEAN NOT NULL DEFAULT FALSE,
    error_message        TEXT,
    created_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(user_id, job_id),
    CONSTRAINT chk_status CHECK (status IN ('PENDING', 'APPLIED', 'INTERVIEW', 'OFFER', 'REJECTED', 'WITHDRAWN'))
);

CREATE INDEX idx_applications_user_id ON applications(user_id);
CREATE INDEX idx_applications_job_id ON applications(job_id);
CREATE INDEX idx_applications_status ON applications(status);
CREATE INDEX idx_applications_created_at ON applications(created_at DESC);

-- ============================================================
-- TRIGGER: Auto-update updated_at timestamps
-- ============================================================
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trigger_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trigger_applications_updated_at
    BEFORE UPDATE ON applications
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
