ALTER TABLE live_class_recordings
    ADD COLUMN live_class_id BIGINT NULL;

ALTER TABLE live_class_recordings
    ADD COLUMN institute_id BIGINT NULL;

ALTER TABLE live_class_recordings
    ADD COLUMN course_id BIGINT NULL;

ALTER TABLE live_class_recordings
    ADD COLUMN batch_id BIGINT NULL;

ALTER TABLE live_class_recordings
    ADD COLUMN teacher_id BIGINT NULL;

ALTER TABLE live_class_recordings
    ADD COLUMN available_at TIMESTAMP NULL;

UPDATE live_class_recordings
SET live_class_id = (SELECT s.id FROM live_class_sessions s WHERE s.id = live_class_recordings.session_id),
    institute_id = (SELECT s.institute_id FROM live_class_sessions s WHERE s.id = live_class_recordings.session_id),
    course_id = (SELECT s.course_id FROM live_class_sessions s WHERE s.id = live_class_recordings.session_id),
    batch_id = (SELECT s.batch_id FROM live_class_sessions s WHERE s.id = live_class_recordings.session_id),
    teacher_id = (SELECT s.host_teacher_id FROM live_class_sessions s WHERE s.id = live_class_recordings.session_id),
    available_at = CASE WHEN processing_status = 'AVAILABLE' THEN COALESCE(recording_ended_at, updated_at) ELSE NULL END;

CREATE INDEX idx_live_class_recordings_student_visibility
    ON live_class_recordings (institute_id, batch_id, processing_status, visible_to_students);

CREATE INDEX idx_live_class_recordings_live_class_id
    ON live_class_recordings (live_class_id);

CREATE INDEX idx_live_class_recordings_available_at
    ON live_class_recordings (available_at);

CREATE INDEX idx_live_class_recordings_object_key
    ON live_class_recordings (object_key);
