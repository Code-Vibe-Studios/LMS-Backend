CREATE TABLE live_class_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    institute_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    host_teacher_id BIGINT NOT NULL,
    created_by_admin_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    provider VARCHAR(20) NOT NULL,
    jitsi_domain VARCHAR(255) NOT NULL,
    room_name VARCHAR(255) NOT NULL,
    scheduled_start_at TIMESTAMP NOT NULL,
    scheduled_end_at TIMESTAMP NOT NULL,
    actual_start_at TIMESTAMP NULL,
    actual_end_at TIMESTAMP NULL,
    status VARCHAR(20) NOT NULL,
    recording_status VARCHAR(20) NOT NULL,
    auto_record_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    attendance_required BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_live_class_sessions_institute FOREIGN KEY (institute_id) REFERENCES institutes (id),
    CONSTRAINT fk_live_class_sessions_course FOREIGN KEY (course_id) REFERENCES courses (id),
    CONSTRAINT fk_live_class_sessions_batch FOREIGN KEY (batch_id) REFERENCES batches (id),
    CONSTRAINT fk_live_class_sessions_host_teacher FOREIGN KEY (host_teacher_id) REFERENCES users (id),
    CONSTRAINT fk_live_class_sessions_created_by_admin FOREIGN KEY (created_by_admin_id) REFERENCES users (id),
    CONSTRAINT uq_live_class_sessions_room_name UNIQUE (room_name),
    CONSTRAINT chk_live_class_sessions_provider CHECK (provider IN ('JITSI')),
    CONSTRAINT chk_live_class_sessions_status CHECK (status IN ('SCHEDULED', 'LIVE', 'COMPLETED', 'CANCELLED', 'FAILED')),
    CONSTRAINT chk_live_class_sessions_recording_status CHECK (recording_status IN ('NOT_STARTED', 'RECORDING', 'PROCESSING', 'AVAILABLE', 'FAILED'))
);

CREATE INDEX idx_live_class_sessions_institute_status_start
    ON live_class_sessions (institute_id, status, scheduled_start_at);

CREATE INDEX idx_live_class_sessions_batch
    ON live_class_sessions (batch_id);

CREATE TABLE live_class_participant_events (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(30) NOT NULL,
    event_type VARCHAR(20) NOT NULL,
    event_at TIMESTAMP NOT NULL,
    source VARCHAR(20) NOT NULL,
    CONSTRAINT fk_live_class_participant_events_session FOREIGN KEY (session_id) REFERENCES live_class_sessions (id),
    CONSTRAINT fk_live_class_participant_events_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_live_class_participant_events_role CHECK (role IN ('INSTITUTE_ADMIN', 'TEACHER', 'STUDENT')),
    CONSTRAINT chk_live_class_participant_events_type CHECK (event_type IN ('JOIN', 'LEAVE')),
    CONSTRAINT chk_live_class_participant_events_source CHECK (source IN ('LMS', 'JITSI_WEBHOOK', 'RECONCILED'))
);

CREATE INDEX idx_live_class_participant_events_session_user
    ON live_class_participant_events (session_id, user_id);

CREATE TABLE live_class_attendance (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    first_join_at TIMESTAMP NULL,
    last_leave_at TIMESTAMP NULL,
    total_minutes BIGINT NOT NULL DEFAULT 0,
    present_flag BOOLEAN NOT NULL DEFAULT FALSE,
    join_count INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_live_class_attendance_session FOREIGN KEY (session_id) REFERENCES live_class_sessions (id),
    CONSTRAINT fk_live_class_attendance_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT uq_live_class_attendance_session_student UNIQUE (session_id, student_id),
    CONSTRAINT chk_live_class_attendance_total_minutes CHECK (total_minutes >= 0),
    CONSTRAINT chk_live_class_attendance_join_count CHECK (join_count >= 0)
);

CREATE INDEX idx_live_class_attendance_session_student
    ON live_class_attendance (session_id, student_id);

CREATE TABLE live_class_recordings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT NOT NULL,
    storage_provider VARCHAR(20) NOT NULL,
    bucket_name VARCHAR(100) NOT NULL,
    object_key VARCHAR(1000) NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    mime_type VARCHAR(255) NOT NULL,
    size_bytes BIGINT NOT NULL,
    duration_seconds BIGINT NULL,
    checksum VARCHAR(255) NULL,
    recording_started_at TIMESTAMP NULL,
    recording_ended_at TIMESTAMP NULL,
    processing_status VARCHAR(20) NOT NULL,
    visible_to_students BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_live_class_recordings_session FOREIGN KEY (session_id) REFERENCES live_class_sessions (id),
    CONSTRAINT uq_live_class_recordings_session UNIQUE (session_id),
    CONSTRAINT chk_live_class_recordings_provider CHECK (storage_provider IN ('R2')),
    CONSTRAINT chk_live_class_recordings_status CHECK (processing_status IN ('NOT_STARTED', 'RECORDING', 'PROCESSING', 'AVAILABLE', 'FAILED')),
    CONSTRAINT chk_live_class_recordings_size CHECK (size_bytes >= 0),
    CONSTRAINT chk_live_class_recordings_duration CHECK (duration_seconds IS NULL OR duration_seconds >= 0)
);
