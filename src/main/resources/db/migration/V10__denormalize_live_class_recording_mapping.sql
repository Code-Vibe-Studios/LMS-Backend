ALTER TABLE live_class_recordings
    ADD COLUMN live_class_id BIGINT NULL AFTER session_id,
    ADD COLUMN institute_id BIGINT NULL AFTER live_class_id,
    ADD COLUMN course_id BIGINT NULL AFTER institute_id,
    ADD COLUMN batch_id BIGINT NULL AFTER course_id,
    ADD COLUMN teacher_id BIGINT NULL AFTER batch_id,
    ADD COLUMN available_at TIMESTAMP NULL AFTER recording_ended_at;

UPDATE live_class_recordings r
    JOIN live_class_sessions s ON s.id = r.session_id
SET r.live_class_id = s.id,
    r.institute_id = s.institute_id,
    r.course_id = s.course_id,
    r.batch_id = s.batch_id,
    r.teacher_id = s.host_teacher_id,
    r.available_at = CASE WHEN r.processing_status = 'AVAILABLE' THEN COALESCE(r.recording_ended_at, r.updated_at) ELSE NULL END;

CREATE INDEX idx_live_class_recordings_student_visibility
    ON live_class_recordings (institute_id, batch_id, processing_status, visible_to_students);

CREATE INDEX idx_live_class_recordings_live_class_id
    ON live_class_recordings (live_class_id);

CREATE INDEX idx_live_class_recordings_available_at
    ON live_class_recordings (available_at);

CREATE INDEX idx_live_class_recordings_object_key
    ON live_class_recordings (object_key(255));
