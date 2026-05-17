ALTER TABLE assessments
    ADD COLUMN shuffle_options BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE assessments
    DROP CONSTRAINT chk_assessments_status;

ALTER TABLE assessments
    ADD CONSTRAINT chk_assessments_status
        CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED', 'ARCHIVED'));

ALTER TABLE assessment_attempts
    ADD COLUMN score DECIMAL(10,2) NULL;

ALTER TABLE assessment_attempts
    ADD COLUMN percentage DECIMAL(7,2) NULL;

ALTER TABLE assessment_attempts
    ADD COLUMN passed BOOLEAN NULL;

ALTER TABLE assessment_attempts
    ADD COLUMN time_taken_seconds BIGINT NULL;

ALTER TABLE assessment_attempts
    DROP CONSTRAINT chk_assessment_attempts_status;

ALTER TABLE assessment_attempts
    ADD CONSTRAINT chk_assessment_attempts_status
        CHECK (
            status IN (
                'IN_PROGRESS',
                'SUBMITTED',
                'AUTO_SUBMITTED',
                'EVALUATED',
                'AUTO_EVALUATED',
                'MANUAL_EVALUATION_PENDING',
                'MANUALLY_EVALUATED',
                'RESULT_PUBLISHED'
            )
        );

ALTER TABLE assessment_answers
    ADD COLUMN evaluated_by_user_id BIGINT NULL;

ALTER TABLE assessment_answers
    ADD COLUMN evaluated_at TIMESTAMP NULL;

ALTER TABLE assessment_answers
    ADD CONSTRAINT fk_assessment_answers_evaluated_by_user
        FOREIGN KEY (evaluated_by_user_id) REFERENCES users (id);

ALTER TABLE assessment_results
    ADD COLUMN grade VARCHAR(20) NULL;

ALTER TABLE assessment_results
    ADD COLUMN passed BOOLEAN NULL;

ALTER TABLE assessment_results
    ADD COLUMN published BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE assessment_results
    ADD COLUMN published_by_user_id BIGINT NULL;

ALTER TABLE assessment_results
    ADD COLUMN overall_feedback TEXT NULL;

ALTER TABLE assessment_results
    ADD CONSTRAINT fk_assessment_results_published_by_user
        FOREIGN KEY (published_by_user_id) REFERENCES users (id);

UPDATE assessment_attempts
SET time_taken_seconds = time_spent_seconds
WHERE time_taken_seconds IS NULL;

UPDATE assessment_results
SET passed = CASE WHEN result_status = 'PASS' THEN TRUE ELSE FALSE END
WHERE passed IS NULL;

UPDATE assessment_results
SET published = CASE WHEN published_at IS NULL THEN FALSE ELSE TRUE END;

CREATE TABLE assessment_email_notifications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    attempt_id BIGINT NULL,
    recipient_user_id BIGINT NOT NULL,
    recipient_email VARCHAR(150) NOT NULL,
    notification_type VARCHAR(60) NOT NULL,
    status VARCHAR(20) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    error_message TEXT NULL,
    queued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assessment_email_notifications_assessment
        FOREIGN KEY (assessment_id) REFERENCES assessments (id) ON DELETE CASCADE,
    CONSTRAINT fk_assessment_email_notifications_attempt
        FOREIGN KEY (attempt_id) REFERENCES assessment_attempts (id) ON DELETE SET NULL,
    CONSTRAINT fk_assessment_email_notifications_recipient
        FOREIGN KEY (recipient_user_id) REFERENCES users (id),
    CONSTRAINT chk_assessment_email_notifications_type CHECK (
        notification_type IN (
            'ASSESSMENT_PUBLISHED',
            'ASSESSMENT_SCHEDULE_UPDATED',
            'ASSESSMENT_CLOSED',
            'ASSESSMENT_REMINDER',
            'ATTEMPT_SUBMITTED_TEACHER_NOTIFICATION',
            'RESULT_PUBLISHED',
            'MANUAL_EVALUATION_PENDING'
        )
    ),
    CONSTRAINT chk_assessment_email_notifications_status CHECK (
        status IN ('QUEUED', 'SENT', 'FAILED', 'SKIPPED')
    )
);

CREATE INDEX idx_assessments_institute_batch_status ON assessments (institute_id, batch_id, status);
CREATE INDEX idx_assessments_institute_course_status ON assessments (institute_id, course_id, status);
CREATE INDEX idx_assessment_attempts_assessment_status ON assessment_attempts (assessment_id, status);
CREATE INDEX idx_assessment_results_assessment_student ON assessment_results (assessment_id, student_id);
CREATE INDEX idx_assessment_email_notifications_assessment_type_status
    ON assessment_email_notifications (assessment_id, notification_type, status);
CREATE INDEX idx_assessment_email_notifications_recipient ON assessment_email_notifications (recipient_user_id);
CREATE INDEX idx_assessment_email_notifications_attempt ON assessment_email_notifications (attempt_id);
