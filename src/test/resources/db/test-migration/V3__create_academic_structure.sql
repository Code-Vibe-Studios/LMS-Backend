CREATE TABLE courses (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    institute_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(100) NOT NULL,
    thumbnail_url VARCHAR(500) NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_courses_institute FOREIGN KEY (institute_id) REFERENCES institutes (id),
    CONSTRAINT chk_courses_status CHECK (status IN ('DRAFT', 'PUBLISHED'))
);

CREATE TABLE batches (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    institute_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_batches_institute FOREIGN KEY (institute_id) REFERENCES institutes (id),
    CONSTRAINT fk_batches_course FOREIGN KEY (course_id) REFERENCES courses (id),
    CONSTRAINT chk_batches_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE batch_teachers (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    batch_id BIGINT NOT NULL,
    teacher_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_batch_teachers_batch FOREIGN KEY (batch_id) REFERENCES batches (id) ON DELETE CASCADE,
    CONSTRAINT fk_batch_teachers_teacher FOREIGN KEY (teacher_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_batch_teacher UNIQUE (batch_id, teacher_id)
);

CREATE TABLE batch_students (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    batch_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_batch_students_batch FOREIGN KEY (batch_id) REFERENCES batches (id) ON DELETE CASCADE,
    CONSTRAINT fk_batch_students_student FOREIGN KEY (student_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_batch_student UNIQUE (batch_id, student_id)
);

CREATE INDEX idx_courses_institute_id ON courses (institute_id);
CREATE INDEX idx_courses_status ON courses (status);
CREATE INDEX idx_batches_institute_id ON batches (institute_id);
CREATE INDEX idx_batches_course_id ON batches (course_id);
CREATE INDEX idx_batch_teachers_batch_id ON batch_teachers (batch_id);
CREATE INDEX idx_batch_teachers_teacher_id ON batch_teachers (teacher_id);
CREATE INDEX idx_batch_students_batch_id ON batch_students (batch_id);
CREATE INDEX idx_batch_students_student_id ON batch_students (student_id);
