CREATE TABLE IF NOT EXISTS file_metadata (
    id BIGINT NOT NULL AUTO_INCREMENT,
    institute_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    uploaded_by_user_id BIGINT NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    storage_key VARCHAR(768) NOT NULL,
    mime_type VARCHAR(255) NOT NULL,
    file_size BIGINT NOT NULL,
    uploaded_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uq_file_metadata_storage_key UNIQUE (storage_key),

    CONSTRAINT fk_file_metadata_institute
        FOREIGN KEY (institute_id) REFERENCES institutes (id),

    CONSTRAINT fk_file_metadata_course
        FOREIGN KEY (course_id) REFERENCES courses (id),

    CONSTRAINT fk_file_metadata_batch
        FOREIGN KEY (batch_id) REFERENCES batches (id),

    CONSTRAINT fk_file_metadata_uploaded_by
        FOREIGN KEY (uploaded_by_user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_file_metadata_institute_course_batch
    ON file_metadata (institute_id, course_id, batch_id);

CREATE INDEX idx_file_metadata_uploaded_by
    ON file_metadata (uploaded_by_user_id);

CREATE INDEX idx_file_metadata_uploaded_at
    ON file_metadata (uploaded_at);