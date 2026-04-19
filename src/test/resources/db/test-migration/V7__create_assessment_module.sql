CREATE TABLE assessments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    institute_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    created_by_user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    instructions TEXT NULL,
    type VARCHAR(20) NOT NULL,
    total_marks DECIMAL(10,2) NOT NULL,
    pass_marks DECIMAL(10,2) NOT NULL,
    duration_minutes INT NOT NULL,
    start_at TIMESTAMP NOT NULL,
    end_at TIMESTAMP NOT NULL,
    max_attempts INT NOT NULL,
    allow_late_submission BOOLEAN NOT NULL DEFAULT FALSE,
    shuffle_questions BOOLEAN NOT NULL DEFAULT FALSE,
    result_publish_mode VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assessments_institute FOREIGN KEY (institute_id) REFERENCES institutes (id),
    CONSTRAINT fk_assessments_course FOREIGN KEY (course_id) REFERENCES courses (id),
    CONSTRAINT fk_assessments_batch FOREIGN KEY (batch_id) REFERENCES batches (id),
    CONSTRAINT fk_assessments_created_by_user FOREIGN KEY (created_by_user_id) REFERENCES users (id),
    CONSTRAINT chk_assessments_type CHECK (type IN ('PRACTICE', 'QUIZ', 'EXAM', 'GRADED')),
    CONSTRAINT chk_assessments_total_marks CHECK (total_marks > 0),
    CONSTRAINT chk_assessments_pass_marks CHECK (pass_marks >= 0 AND pass_marks <= total_marks),
    CONSTRAINT chk_assessments_duration_minutes CHECK (duration_minutes > 0),
    CONSTRAINT chk_assessments_schedule CHECK (end_at > start_at),
    CONSTRAINT chk_assessments_max_attempts CHECK (max_attempts > 0),
    CONSTRAINT chk_assessments_result_publish_mode CHECK (
        result_publish_mode IN ('IMMEDIATE', 'AFTER_EVALUATION', 'MANUAL_RELEASE')
    ),
    CONSTRAINT chk_assessments_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED'))
);

CREATE TABLE assessment_questions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    question_text TEXT NOT NULL,
    question_type VARCHAR(30) NOT NULL,
    marks DECIMAL(10,2) NOT NULL,
    negative_marks DECIMAL(10,2) NOT NULL DEFAULT 0,
    sort_order INT NOT NULL,
    required_flag BOOLEAN NOT NULL DEFAULT TRUE,
    answer_key_text TEXT NULL,
    explanation TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assessment_questions_assessment FOREIGN KEY (assessment_id) REFERENCES assessments (id) ON DELETE CASCADE,
    CONSTRAINT uk_assessment_questions_assessment_sort_order UNIQUE (assessment_id, sort_order),
    CONSTRAINT chk_assessment_questions_type CHECK (
        question_type IN ('SINGLE_CHOICE', 'MULTIPLE_CHOICE', 'TRUE_FALSE', 'SHORT_ANSWER', 'LONG_ANSWER')
    ),
    CONSTRAINT chk_assessment_questions_marks CHECK (marks > 0),
    CONSTRAINT chk_assessment_questions_negative_marks CHECK (negative_marks >= 0),
    CONSTRAINT chk_assessment_questions_sort_order CHECK (sort_order > 0)
);

CREATE TABLE assessment_options (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    question_id BIGINT NOT NULL,
    option_text TEXT NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INT NOT NULL,
    CONSTRAINT fk_assessment_options_question FOREIGN KEY (question_id) REFERENCES assessment_questions (id) ON DELETE CASCADE,
    CONSTRAINT uk_assessment_options_question_sort_order UNIQUE (question_id, sort_order),
    CONSTRAINT chk_assessment_options_sort_order CHECK (sort_order > 0)
);

CREATE TABLE assessment_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    attempt_number INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    started_at TIMESTAMP NOT NULL,
    submitted_at TIMESTAMP NULL,
    auto_submitted BOOLEAN NOT NULL DEFAULT FALSE,
    time_spent_seconds BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assessment_attempts_assessment FOREIGN KEY (assessment_id) REFERENCES assessments (id) ON DELETE CASCADE,
    CONSTRAINT fk_assessment_attempts_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_assessment_attempts_batch FOREIGN KEY (batch_id) REFERENCES batches (id),
    CONSTRAINT uk_assessment_attempts_assessment_student_attempt UNIQUE (assessment_id, student_id, attempt_number),
    CONSTRAINT chk_assessment_attempts_status CHECK (
        status IN ('IN_PROGRESS', 'SUBMITTED', 'AUTO_SUBMITTED', 'EVALUATED')
    ),
    CONSTRAINT chk_assessment_attempts_attempt_number CHECK (attempt_number > 0),
    CONSTRAINT chk_assessment_attempts_time_spent CHECK (time_spent_seconds >= 0)
);

CREATE TABLE assessment_answers (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    attempt_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    answer_text TEXT NULL,
    subjective_answer_text TEXT NULL,
    awarded_marks DECIMAL(10,2) NULL,
    correctness_status VARCHAR(20) NOT NULL,
    evaluator_feedback TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assessment_answers_attempt FOREIGN KEY (attempt_id) REFERENCES assessment_attempts (id) ON DELETE CASCADE,
    CONSTRAINT fk_assessment_answers_question FOREIGN KEY (question_id) REFERENCES assessment_questions (id),
    CONSTRAINT uk_assessment_answers_attempt_question UNIQUE (attempt_id, question_id),
    CONSTRAINT chk_assessment_answers_correctness_status CHECK (
        correctness_status IN ('CORRECT', 'INCORRECT', 'PARTIAL', 'PENDING')
    )
);

CREATE TABLE assessment_answer_options (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    answer_id BIGINT NOT NULL,
    option_id BIGINT NOT NULL,
    CONSTRAINT fk_assessment_answer_options_answer FOREIGN KEY (answer_id) REFERENCES assessment_answers (id) ON DELETE CASCADE,
    CONSTRAINT fk_assessment_answer_options_option FOREIGN KEY (option_id) REFERENCES assessment_options (id),
    CONSTRAINT uk_assessment_answer_options_answer_option UNIQUE (answer_id, option_id)
);

CREATE TABLE assessment_results (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    attempt_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    total_marks DECIMAL(10,2) NOT NULL,
    obtained_marks DECIMAL(10,2) NOT NULL,
    percentage DECIMAL(7,2) NOT NULL,
    result_status VARCHAR(20) NOT NULL,
    evaluation_status VARCHAR(30) NOT NULL,
    published_at TIMESTAMP NULL,
    evaluated_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assessment_results_assessment FOREIGN KEY (assessment_id) REFERENCES assessments (id) ON DELETE CASCADE,
    CONSTRAINT fk_assessment_results_attempt FOREIGN KEY (attempt_id) REFERENCES assessment_attempts (id) ON DELETE CASCADE,
    CONSTRAINT fk_assessment_results_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_assessment_results_evaluated_by FOREIGN KEY (evaluated_by) REFERENCES users (id),
    CONSTRAINT uk_assessment_results_attempt_id UNIQUE (attempt_id),
    CONSTRAINT chk_assessment_results_result_status CHECK (result_status IN ('PASS', 'FAIL')),
    CONSTRAINT chk_assessment_results_evaluation_status CHECK (
        evaluation_status IN ('PENDING', 'PARTIALLY_EVALUATED', 'EVALUATED')
    ),
    CONSTRAINT chk_assessment_results_total_marks CHECK (total_marks > 0),
    CONSTRAINT chk_assessment_results_obtained_marks CHECK (obtained_marks >= 0),
    CONSTRAINT chk_assessment_results_percentage CHECK (percentage >= 0)
);

CREATE INDEX idx_assessments_institute_id ON assessments (institute_id);
CREATE INDEX idx_assessments_batch_id ON assessments (batch_id);
CREATE INDEX idx_assessments_course_id ON assessments (course_id);
CREATE INDEX idx_assessments_created_by_user_id ON assessments (created_by_user_id);
CREATE INDEX idx_assessments_status ON assessments (status);
CREATE INDEX idx_assessments_institute_status_start_at ON assessments (institute_id, status, start_at);
CREATE INDEX idx_assessments_start_end_at ON assessments (start_at, end_at);
CREATE INDEX idx_assessment_questions_assessment_id ON assessment_questions (assessment_id);
CREATE INDEX idx_assessment_questions_question_type ON assessment_questions (question_type);
CREATE INDEX idx_assessment_options_question_id ON assessment_options (question_id);
CREATE INDEX idx_assessment_attempts_assessment_id ON assessment_attempts (assessment_id);
CREATE INDEX idx_assessment_attempts_student_id ON assessment_attempts (student_id);
CREATE INDEX idx_assessment_attempts_batch_id ON assessment_attempts (batch_id);
CREATE INDEX idx_assessment_attempts_status ON assessment_attempts (status);
CREATE INDEX idx_assessment_attempts_assessment_student ON assessment_attempts (assessment_id, student_id);
CREATE INDEX idx_assessment_answers_attempt_id ON assessment_answers (attempt_id);
CREATE INDEX idx_assessment_answers_question_id ON assessment_answers (question_id);
CREATE INDEX idx_assessment_answers_correctness_status ON assessment_answers (correctness_status);
CREATE INDEX idx_assessment_answer_options_answer_id ON assessment_answer_options (answer_id);
CREATE INDEX idx_assessment_answer_options_option_id ON assessment_answer_options (option_id);
CREATE INDEX idx_assessment_results_assessment_id ON assessment_results (assessment_id);
CREATE INDEX idx_assessment_results_student_id ON assessment_results (student_id);
CREATE INDEX idx_assessment_results_evaluation_status ON assessment_results (evaluation_status);
CREATE INDEX idx_assessment_results_result_status ON assessment_results (result_status);
CREATE INDEX idx_assessment_results_published_at ON assessment_results (published_at);
