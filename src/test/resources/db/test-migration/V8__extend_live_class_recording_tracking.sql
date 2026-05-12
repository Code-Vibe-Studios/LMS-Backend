ALTER TABLE live_class_sessions
    ADD COLUMN recording_processing_started_at TIMESTAMP NULL;

ALTER TABLE live_class_sessions
    ADD COLUMN recording_estimated_available_at TIMESTAMP NULL;

ALTER TABLE live_class_sessions
    ADD COLUMN recording_progress_percent INT NULL;

ALTER TABLE live_class_sessions
    ADD COLUMN recording_status_message VARCHAR(500) NULL;

ALTER TABLE live_class_sessions
    ADD COLUMN recording_failure_reason VARCHAR(1000) NULL;

ALTER TABLE live_class_sessions
    ADD CONSTRAINT chk_live_class_sessions_recording_progress_percent
        CHECK (recording_progress_percent IS NULL OR (recording_progress_percent >= 0 AND recording_progress_percent <= 100));
