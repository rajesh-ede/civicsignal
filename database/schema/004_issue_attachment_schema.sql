
-- ============================================================================
-- CIVICSIGNAL - Issue Attachment Storage Schema
-- File: 004_issue_attachment_schema.sql
-- Requires: 002_issue_domain.sql
-- Database: PostgreSQL 17
-- ============================================================================

BEGIN;

CREATE TABLE issue_attachments (
    id                UUID         NOT NULL,
    report_id         UUID         NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    storage_key       VARCHAR(100) NOT NULL,
    content_type      VARCHAR(100) NOT NULL,
    file_size         BIGINT       NOT NULL,
    created_at        TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_issue_attachments
        PRIMARY KEY (id),

    CONSTRAINT fk_attachment_report
        FOREIGN KEY (report_id)
        REFERENCES issue_reports (id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_issue_attachment_storage_key
        UNIQUE (storage_key),

    CONSTRAINT chk_attachment_filename
        CHECK (
            BTRIM(original_filename) <> ''
            AND CHAR_LENGTH(original_filename) <= 255
        ),

    CONSTRAINT chk_attachment_storage_key
        CHECK (BTRIM(storage_key) <> ''),

    CONSTRAINT chk_attachment_content_type
        CHECK (content_type IN (
            'image/jpeg',
            'image/png',
            'image/webp'
        )),

    CONSTRAINT chk_attachment_file_size
        CHECK (file_size > 0 AND file_size <= 5242880)
);

CREATE INDEX idx_issue_attachments_report
    ON issue_attachments (report_id);

COMMIT;
