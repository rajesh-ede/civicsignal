-- ============================================================================
-- CIVICSIGNAL - Core Civic Issue & Report Domain Schema (Phase 7)
-- File:        002_issue_domain.sql
-- Target DB:   civicsignal_db (PostgreSQL 17)
-- Requires:    001_initial_schema.sql (users, departments)
-- Entities:    IssueCategory       -> issue_categories
--              CivicIssue          -> civic_issues
--              IssueReport         -> issue_reports
--              Assignment          -> assignments
--              Resolution          -> resolutions
--              IssueHistory        -> issue_history
--              DuplicateSuggestion -> duplicate_suggestions
--
-- Notes:
-- - Does NOT modify or recreate users, departments, or department_memberships.
-- - Managed manually (no Flyway/Liquibase configured at this phase).
-- - UUID primary keys and timestamps are supplied by the Java 17 / Spring Boot app.
-- - All foreign keys use ON DELETE RESTRICT to preserve operational & audit history.
-- - Case-insensitive uniqueness uses functional unique indexes without redundant
--   plain UNIQUE constraints.
-- ============================================================================

BEGIN;

-- ----------------------------------------------------------------------------
-- 1. issue_categories (com.civicsignal.issue.IssueCategory)
-- ----------------------------------------------------------------------------
CREATE TABLE issue_categories (
    id                    UUID         NOT NULL,
    name                  VARCHAR(100) NOT NULL,
    code                  VARCHAR(40)  NOT NULL,
    description           TEXT,
    default_department_id UUID,
    active                BOOLEAN      NOT NULL,
    created_at            TIMESTAMPTZ  NOT NULL,
    updated_at            TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_issue_categories
        PRIMARY KEY (id),
    CONSTRAINT fk_issue_category_default_dept
        FOREIGN KEY (default_department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT chk_issue_categories_name_valid
        CHECK (name = BTRIM(name) AND CHAR_LENGTH(name) >= 2),
    CONSTRAINT chk_issue_categories_code_normalized
        CHECK (
            code = UPPER(BTRIM(code))
            AND CHAR_LENGTH(code) >= 2
            AND code ~ '^[A-Z][A-Z0-9_]*$'
        ),
    CONSTRAINT chk_issue_categories_description_length
        CHECK (description IS NULL OR CHAR_LENGTH(description) <= 1000)
);

CREATE UNIQUE INDEX uk_issue_categories_name_lower
    ON issue_categories (LOWER(name));

CREATE UNIQUE INDEX uk_issue_categories_code_lower
    ON issue_categories (LOWER(code));

CREATE INDEX idx_issue_categories_default_dept
    ON issue_categories (default_department_id);

CREATE INDEX idx_issue_categories_active
    ON issue_categories (id)
    WHERE active = true;

-- ----------------------------------------------------------------------------
-- 2. civic_issues (com.civicsignal.issue.CivicIssue)
-- ----------------------------------------------------------------------------
CREATE TABLE civic_issues (
    id                   UUID         NOT NULL,
    issue_code           VARCHAR(32)  NOT NULL,
    title                VARCHAR(150) NOT NULL,
    description          TEXT         NOT NULL,
    category_id          UUID         NOT NULL,
    department_id        UUID,
    latitude             NUMERIC(9,6) NOT NULL,
    longitude            NUMERIC(9,6) NOT NULL,
    location_description VARCHAR(300),
    priority             VARCHAR(20)  NOT NULL,
    status               VARCHAR(30)  NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL,
    updated_at           TIMESTAMPTZ  NOT NULL,
    resolved_at          TIMESTAMPTZ,

    CONSTRAINT pk_civic_issues
        PRIMARY KEY (id),
    CONSTRAINT fk_civic_issue_category
        FOREIGN KEY (category_id) REFERENCES issue_categories (id) ON DELETE RESTRICT,
    CONSTRAINT fk_civic_issue_department
        FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT chk_civic_issues_code_normalized
        CHECK (
            issue_code = UPPER(BTRIM(issue_code))
            AND CHAR_LENGTH(issue_code) >= 3
            AND issue_code ~ '^[A-Z0-9][A-Z0-9_-]*$'
        ),
    CONSTRAINT chk_civic_issues_title_valid
        CHECK (title = BTRIM(title) AND CHAR_LENGTH(title) >= 3),
    CONSTRAINT chk_civic_issues_description_valid
        CHECK (CHAR_LENGTH(BTRIM(description)) >= 5 AND CHAR_LENGTH(description) <= 4000),
    CONSTRAINT chk_civic_issues_latitude
        CHECK (latitude >= -90.000000 AND latitude <= 90.000000),
    CONSTRAINT chk_civic_issues_longitude
        CHECK (longitude >= -180.000000 AND longitude <= 180.000000),
    CONSTRAINT chk_civic_issues_priority
        CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_civic_issues_status
        CHECK (status IN (
            'REPORTED',
            'UNDER_REVIEW',
            'ASSIGNED',
            'IN_PROGRESS',
            'RESOLUTION_SUBMITTED',
            'RESOLVED',
            'REJECTED',
            'REOPENED'
        )),
    CONSTRAINT chk_civic_issues_resolved_consistency
        CHECK (
            (status = 'RESOLVED' AND resolved_at IS NOT NULL)
            OR (status <> 'RESOLVED' AND resolved_at IS NULL)
        ),
    CONSTRAINT chk_civic_issues_resolved_after_created
        CHECK (resolved_at IS NULL OR resolved_at >= created_at)
);

CREATE UNIQUE INDEX uk_civic_issues_code_lower
    ON civic_issues (LOWER(issue_code));

CREATE INDEX idx_civic_issues_status_priority
    ON civic_issues (status, priority);

CREATE INDEX idx_civic_issues_category
    ON civic_issues (category_id);

CREATE INDEX idx_civic_issues_department
    ON civic_issues (department_id);

CREATE INDEX idx_civic_issues_created_at
    ON civic_issues (created_at DESC);

CREATE INDEX idx_civic_issues_location
    ON civic_issues (latitude, longitude);

-- ----------------------------------------------------------------------------
-- 3. issue_reports (com.civicsignal.report.IssueReport)
-- ----------------------------------------------------------------------------
CREATE TABLE issue_reports (
    id                   UUID         NOT NULL,
    citizen_id           UUID         NOT NULL,
    civic_issue_id       UUID,
    category_id          UUID         NOT NULL,
    description          TEXT         NOT NULL,
    latitude             NUMERIC(9,6) NOT NULL,
    longitude            NUMERIC(9,6) NOT NULL,
    location_description VARCHAR(300),
    status               VARCHAR(30)  NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL,
    updated_at           TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_issue_reports
        PRIMARY KEY (id),
    CONSTRAINT fk_issue_report_citizen
        FOREIGN KEY (citizen_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_issue_report_civic_issue
        FOREIGN KEY (civic_issue_id) REFERENCES civic_issues (id) ON DELETE RESTRICT,
    CONSTRAINT fk_issue_report_category
        FOREIGN KEY (category_id) REFERENCES issue_categories (id) ON DELETE RESTRICT,
    CONSTRAINT chk_issue_reports_description_valid
        CHECK (CHAR_LENGTH(BTRIM(description)) >= 5 AND CHAR_LENGTH(description) <= 4000),
    CONSTRAINT chk_issue_reports_latitude
        CHECK (latitude >= -90.000000 AND latitude <= 90.000000),
    CONSTRAINT chk_issue_reports_longitude
        CHECK (longitude >= -180.000000 AND longitude <= 180.000000),
    CONSTRAINT chk_issue_reports_status
        CHECK (status IN ('SUBMITTED', 'LINKED', 'UNDER_REVIEW', 'ACCEPTED', 'REJECTED')),
    CONSTRAINT chk_issue_reports_linked_issue
        CHECK (status <> 'LINKED' OR civic_issue_id IS NOT NULL)
);

CREATE INDEX idx_issue_reports_citizen
    ON issue_reports (citizen_id);

CREATE INDEX idx_issue_reports_civic_issue
    ON issue_reports (civic_issue_id);

CREATE INDEX idx_issue_reports_category
    ON issue_reports (category_id);

CREATE INDEX idx_issue_reports_status_created
    ON issue_reports (status, created_at DESC);

CREATE INDEX idx_issue_reports_location
    ON issue_reports (latitude, longitude);

-- ----------------------------------------------------------------------------
-- 4. assignments (com.civicsignal.assignment.Assignment)
-- ----------------------------------------------------------------------------
CREATE TABLE assignments (
    id              UUID        NOT NULL,
    civic_issue_id  UUID        NOT NULL,
    field_worker_id UUID        NOT NULL,
    assigned_by_id  UUID        NOT NULL,
    status          VARCHAR(20) NOT NULL,
    assigned_at     TIMESTAMPTZ NOT NULL,
    started_at      TIMESTAMPTZ,
    completed_at    TIMESTAMPTZ,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_assignments
        PRIMARY KEY (id),
    CONSTRAINT fk_assignment_civic_issue
        FOREIGN KEY (civic_issue_id) REFERENCES civic_issues (id) ON DELETE RESTRICT,
    CONSTRAINT fk_assignment_field_worker
        FOREIGN KEY (field_worker_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_assignment_assigned_by
        FOREIGN KEY (assigned_by_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_assignments_status
        CHECK (status IN ('ASSIGNED', 'ACCEPTED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT chk_assignments_notes_length
        CHECK (notes IS NULL OR CHAR_LENGTH(notes) <= 2000),
    CONSTRAINT chk_assignments_started_after_assigned
        CHECK (started_at IS NULL OR started_at >= assigned_at),
    CONSTRAINT chk_assignments_completed_after_assigned
        CHECK (completed_at IS NULL OR completed_at >= assigned_at),
    CONSTRAINT chk_assignments_completed_after_started
        CHECK (started_at IS NULL OR completed_at IS NULL OR completed_at >= started_at),
    CONSTRAINT chk_assignments_in_progress_started
        CHECK (status <> 'IN_PROGRESS' OR started_at IS NOT NULL),
    CONSTRAINT chk_assignments_completed_consistency
        CHECK (
            (status = 'COMPLETED' AND completed_at IS NOT NULL)
            OR (status <> 'COMPLETED' AND completed_at IS NULL)
        )
);

CREATE INDEX idx_assignments_issue_status
    ON assignments (civic_issue_id, status);

CREATE INDEX idx_assignments_worker_status
    ON assignments (field_worker_id, status);

CREATE INDEX idx_assignments_assigned_by
    ON assignments (assigned_by_id);

CREATE INDEX idx_assignments_assigned_at
    ON assignments (assigned_at DESC);

-- ----------------------------------------------------------------------------
-- 5. resolutions (com.civicsignal.resolution.Resolution)
-- ----------------------------------------------------------------------------
CREATE TABLE resolutions (
    id               UUID        NOT NULL,
    civic_issue_id   UUID        NOT NULL,
    assignment_id    UUID        NOT NULL,
    submitted_by_id  UUID        NOT NULL,
    work_description TEXT        NOT NULL,
    status           VARCHAR(20) NOT NULL,
    submitted_at     TIMESTAMPTZ NOT NULL,
    reviewed_by_id   UUID,
    reviewed_at      TIMESTAMPTZ,
    review_remarks   TEXT,
    created_at       TIMESTAMPTZ NOT NULL,
    updated_at       TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_resolutions
        PRIMARY KEY (id),
    CONSTRAINT fk_resolution_civic_issue
        FOREIGN KEY (civic_issue_id) REFERENCES civic_issues (id) ON DELETE RESTRICT,
    CONSTRAINT fk_resolution_assignment
        FOREIGN KEY (assignment_id) REFERENCES assignments (id) ON DELETE RESTRICT,
    CONSTRAINT fk_resolution_submitted_by
        FOREIGN KEY (submitted_by_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_resolution_reviewed_by
        FOREIGN KEY (reviewed_by_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_resolutions_work_description
        CHECK (CHAR_LENGTH(BTRIM(work_description)) >= 5 AND CHAR_LENGTH(work_description) <= 4000),
    CONSTRAINT chk_resolutions_review_remarks_length
        CHECK (review_remarks IS NULL OR CHAR_LENGTH(review_remarks) <= 2000),
    CONSTRAINT chk_resolutions_status
        CHECK (status IN ('SUBMITTED', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_resolutions_reviewed_after_submitted
        CHECK (reviewed_at IS NULL OR reviewed_at >= submitted_at),
    CONSTRAINT chk_resolutions_review_consistency
        CHECK (
            (status = 'SUBMITTED' AND reviewed_by_id IS NULL AND reviewed_at IS NULL)
            OR (status IN ('APPROVED', 'REJECTED') AND reviewed_by_id IS NOT NULL AND reviewed_at IS NOT NULL)
        )
);

CREATE INDEX idx_resolutions_civic_issue
    ON resolutions (civic_issue_id);

CREATE INDEX idx_resolutions_assignment
    ON resolutions (assignment_id);

CREATE INDEX idx_resolutions_status_submitted
    ON resolutions (status, submitted_at DESC);

CREATE INDEX idx_resolutions_submitted_by
    ON resolutions (submitted_by_id);

-- ----------------------------------------------------------------------------
-- 6. issue_history (com.civicsignal.issue.IssueHistory) - append-only
-- ----------------------------------------------------------------------------
CREATE TABLE issue_history (
    id              UUID         NOT NULL,
    civic_issue_id  UUID         NOT NULL,
    actor_id        UUID,
    previous_status VARCHAR(30),
    new_status      VARCHAR(30)  NOT NULL,
    action          VARCHAR(500) NOT NULL,
    occurred_at     TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_issue_history
        PRIMARY KEY (id),
    CONSTRAINT fk_issue_history_civic_issue
        FOREIGN KEY (civic_issue_id) REFERENCES civic_issues (id) ON DELETE RESTRICT,
    CONSTRAINT fk_issue_history_actor
        FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_issue_history_previous_status
        CHECK (previous_status IS NULL OR previous_status IN (
            'REPORTED',
            'UNDER_REVIEW',
            'ASSIGNED',
            'IN_PROGRESS',
            'RESOLUTION_SUBMITTED',
            'RESOLVED',
            'REJECTED',
            'REOPENED'
        )),
    CONSTRAINT chk_issue_history_new_status
        CHECK (new_status IN (
            'REPORTED',
            'UNDER_REVIEW',
            'ASSIGNED',
            'IN_PROGRESS',
            'RESOLUTION_SUBMITTED',
            'RESOLVED',
            'REJECTED',
            'REOPENED'
        )),
    CONSTRAINT chk_issue_history_action_valid
        CHECK (action = BTRIM(action) AND CHAR_LENGTH(action) >= 2)
);

CREATE INDEX idx_issue_history_issue_occurred
    ON issue_history (civic_issue_id, occurred_at DESC);

CREATE INDEX idx_issue_history_actor
    ON issue_history (actor_id);

-- ----------------------------------------------------------------------------
-- 7. duplicate_suggestions (com.civicsignal.intelligence.DuplicateSuggestion)
-- ----------------------------------------------------------------------------
CREATE TABLE duplicate_suggestions (
    id                 UUID         NOT NULL,
    source_report_id   UUID         NOT NULL,
    suggested_issue_id UUID         NOT NULL,
    similarity_score   NUMERIC(5,4),
    status             VARCHAR(20)  NOT NULL,
    created_at         TIMESTAMPTZ  NOT NULL,
    reviewed_at        TIMESTAMPTZ,
    reviewed_by_id     UUID,
    updated_at         TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_duplicate_suggestions
        PRIMARY KEY (id),
    CONSTRAINT fk_dup_suggestion_report
        FOREIGN KEY (source_report_id) REFERENCES issue_reports (id) ON DELETE RESTRICT,
    CONSTRAINT fk_dup_suggestion_issue
        FOREIGN KEY (suggested_issue_id) REFERENCES civic_issues (id) ON DELETE RESTRICT,
    CONSTRAINT fk_dup_suggestion_reviewed_by
        FOREIGN KEY (reviewed_by_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT uk_dup_suggestion_report_issue
        UNIQUE (source_report_id, suggested_issue_id),
    CONSTRAINT chk_dup_suggestion_score_range
        CHECK (similarity_score IS NULL OR (similarity_score >= 0.0000 AND similarity_score <= 1.0000)),
    CONSTRAINT chk_dup_suggestion_status
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
    CONSTRAINT chk_dup_suggestion_reviewed_after_created
        CHECK (reviewed_at IS NULL OR reviewed_at >= created_at),
    CONSTRAINT chk_dup_suggestion_review_consistency
        CHECK (
            (status = 'PENDING' AND reviewed_at IS NULL AND reviewed_by_id IS NULL)
            OR (status IN ('ACCEPTED', 'REJECTED') AND reviewed_at IS NOT NULL AND reviewed_by_id IS NOT NULL)
        )
);

CREATE INDEX idx_dup_suggestions_status_created
    ON duplicate_suggestions (status, created_at DESC);

CREATE INDEX idx_dup_suggestions_issue
    ON duplicate_suggestions (suggested_issue_id);

COMMIT;
