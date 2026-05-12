ALTER TABLE live_class_recordings
    DROP CONSTRAINT chk_live_class_recordings_provider;

ALTER TABLE live_class_recordings
    ADD COLUMN external_session_id VARCHAR(255) NULL;

ALTER TABLE live_class_recordings
    ADD COLUMN room_name VARCHAR(255) NULL;

ALTER TABLE live_class_recordings
    ADD COLUMN metadata_object_key VARCHAR(1000) NULL;

ALTER TABLE live_class_recordings
    ADD COLUMN recording_url VARCHAR(1000) NULL;

ALTER TABLE live_class_recordings
    ADD COLUMN failure_reason VARCHAR(1000) NULL;

ALTER TABLE live_class_recordings
    ALTER COLUMN storage_provider DROP NOT NULL;

ALTER TABLE live_class_recordings
    ALTER COLUMN bucket_name DROP NOT NULL;

ALTER TABLE live_class_recordings
    ALTER COLUMN object_key DROP NOT NULL;

ALTER TABLE live_class_recordings
    ALTER COLUMN original_file_name DROP NOT NULL;

ALTER TABLE live_class_recordings
    ALTER COLUMN mime_type DROP NOT NULL;

ALTER TABLE live_class_recordings
    ALTER COLUMN size_bytes DROP NOT NULL;

ALTER TABLE live_class_recordings
    ADD CONSTRAINT chk_live_class_recordings_provider
        CHECK (storage_provider IS NULL OR storage_provider IN ('R2', 'CLOUDFLARE_R2'));

CREATE UNIQUE INDEX uq_live_class_recordings_external_session_id
    ON live_class_recordings (external_session_id);

CREATE INDEX idx_live_class_recordings_room_name
    ON live_class_recordings (room_name);
