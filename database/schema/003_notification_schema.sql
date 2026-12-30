
-- ============================================================================
-- CIVICSIGNAL - Notification Module Schema
-- File: 003_notification_schema.sql
-- Target: PostgreSQL 17
-- Requires: 001_initial_schema.sql
-- ============================================================================

BEGIN;

CREATE TABLE notifications (
    id                  UUID         NOT NULL,
    user_id             UUID         NOT NULL,
    notification_type   VARCHAR(50)  NOT NULL,
    title               VARCHAR(150) NOT NULL,
    message             VARCHAR(1000) NOT NULL,
    related_entity_type VARCHAR(40),
    related_entity_id   UUID,
    read_at             TIMESTAMPTZ,
    created_at          TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_notifications
        PRIMARY KEY (id),

    CONSTRAINT fk_notifications_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_notifications_type
        CHECK (notification_type IN (
            'REPORT_STATUS_CHANGED',
            'ISSUE_ASSIGNED',
            'ASSIGNMENT_STATUS_CHANGED',
            'RESOLUTION_SUBMITTED',
            'RESOLUTION_REVIEWED',
            'DUPLICATE_SUGGESTION_CREATED',
            'GENERAL'
        )),

    CONSTRAINT chk_notifications_title
        CHECK (BTRIM(title) <> ''),

    CONSTRAINT chk_notifications_message
        CHECK (BTRIM(message) <> ''),

    CONSTRAINT chk_notifications_related_entity_type
        CHECK (
            related_entity_type IS NULL
            OR related_entity_type IN (
                'ISSUE',
                'REPORT',
                'ASSIGNMENT',
                'RESOLUTION',
                'DUPLICATE_SUGGESTION'
            )
        )
);

-- User notification history, newest first.
CREATE INDEX idx_notifications_user_created
    ON notifications (user_id, created_at DESC);

-- Efficient unread notification retrieval.
CREATE INDEX idx_notifications_user_unread
    ON notifications (user_id, created_at DESC)
    WHERE read_at IS NULL;

COMMIT;
