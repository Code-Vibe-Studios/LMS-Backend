CREATE TABLE course_contents (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    institute_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    content_type VARCHAR(20) NOT NULL,
    file_name VARCHAR(255) NULL,
    original_file_name VARCHAR(255) NULL,
    content_type_mime VARCHAR(255) NULL,
    file_size BIGINT NULL,
    storage_provider VARCHAR(20) NULL,
    storage_bucket VARCHAR(100) NULL,
    object_key VARCHAR(1000) NULL,
    public_url VARCHAR(1000) NULL,
    external_url VARCHAR(1000) NULL,
    duration_seconds BIGINT NULL,
    thumbnail_url VARCHAR(1000) NULL,
    order_index INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,
    upload_completed BOOLEAN NOT NULL DEFAULT FALSE,
    uploaded_by_user_id BIGINT NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_course_contents_institute FOREIGN KEY (institute_id) REFERENCES institutes (id),
    CONSTRAINT fk_course_contents_course FOREIGN KEY (course_id) REFERENCES courses (id),
    CONSTRAINT fk_course_contents_batch FOREIGN KEY (batch_id) REFERENCES batches (id),
    CONSTRAINT fk_course_contents_uploaded_by FOREIGN KEY (uploaded_by_user_id) REFERENCES users (id),
    CONSTRAINT chk_course_contents_type CHECK (content_type IN ('VIDEO', 'PDF', 'LINK')),
    CONSTRAINT chk_course_contents_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT chk_course_contents_storage_provider CHECK (storage_provider IS NULL OR storage_provider IN ('R2')),
    CONSTRAINT chk_course_contents_order_index CHECK (order_index >= 0),
    CONSTRAINT chk_course_contents_file_size CHECK (file_size IS NULL OR file_size >= 0),
    CONSTRAINT chk_course_contents_duration CHECK (duration_seconds IS NULL OR duration_seconds >= 0)
);

CREATE TABLE student_content_progress (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    institute_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    content_id BIGINT NOT NULL,
    progress_percent INT NOT NULL DEFAULT 0,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    last_accessed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_student_content_progress_institute FOREIGN KEY (institute_id) REFERENCES institutes (id),
    CONSTRAINT fk_student_content_progress_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_student_content_progress_content FOREIGN KEY (content_id) REFERENCES course_contents (id),
    CONSTRAINT uk_student_content_progress UNIQUE (student_id, content_id),
    CONSTRAINT chk_student_content_progress_percent CHECK (progress_percent >= 0 AND progress_percent <= 100)
);

CREATE INDEX idx_course_contents_institute_id ON course_contents (institute_id);
CREATE INDEX idx_course_contents_course_id ON course_contents (course_id);
CREATE INDEX idx_course_contents_batch_id ON course_contents (batch_id);
CREATE INDEX idx_course_contents_status ON course_contents (status);
CREATE INDEX idx_course_contents_content_type ON course_contents (content_type);
CREATE INDEX idx_course_contents_uploaded_by_user_id ON course_contents (uploaded_by_user_id);
CREATE INDEX idx_course_contents_deleted ON course_contents (deleted);
CREATE INDEX idx_course_contents_batch_order ON course_contents (batch_id, order_index);
CREATE INDEX idx_student_content_progress_student_id ON student_content_progress (student_id);
CREATE INDEX idx_student_content_progress_content_id ON student_content_progress (content_id);
