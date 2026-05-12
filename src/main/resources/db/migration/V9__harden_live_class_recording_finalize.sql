ALTER TABLE live_class_recordings
    DROP CHECK chk_live_class_recordings_provider;

ALTER TABLE live_class_recordings
    ADD COLUMN external_session_id VARCHAR(255) NULL AFTER session_id,
    ADD COLUMN room_name VARCHAR(255) NULL AFTER external_session_id,
    ADD COLUMN metadata_object_key VARCHAR(1000) NULL AFTER object_key,
    ADD COLUMN recording_url VARCHAR(1000) NULL AFTER metadata_object_key,
    ADD COLUMN failure_reason VARCHAR(1000) NULL AFTER processing_status;

ALTER TABLE live_class_recordings
    MODIFY storage_provider VARCHAR(20) NULL,
    MODIFY bucket_name VARCHAR(100) NULL,
    MODIFY object_key VARCHAR(1000) NULL,
    MODIFY original_file_name VARCHAR(255) NULL,
    MODIFY mime_type VARCHAR(255) NULL,
    MODIFY size_bytes BIGINT NULL;

ALTER TABLE live_class_recordings
    ADD CONSTRAINT chk_live_class_recordings_provider
        CHECK (storage_provider IS NULL OR storage_provider IN ('R2', 'CLOUDFLARE_R2'));

CREATE UNIQUE INDEX uq_live_class_recordings_external_session_id
    ON live_class_recordings (external_session_id);

CREATE INDEX idx_live_class_recordings_room_name
    ON live_class_recordings (room_name);
