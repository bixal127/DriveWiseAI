-- DriveWise AI schema (MySQL 8 / MariaDB 10.4+)

CREATE TABLE users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL,
    email         VARCHAR(150) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    phone         VARCHAR(20),
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    DATETIME(6)  NOT NULL,
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT ck_users_role CHECK (role IN ('ADMIN', 'INSTRUCTOR', 'STUDENT'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE courses (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    name               VARCHAR(120)  NOT NULL,
    description        TEXT,
    license_category   VARCHAR(5)    NOT NULL,
    duration_days      INT           NOT NULL,
    practical_sessions INT           NOT NULL,
    fee                DECIMAL(10, 2) NOT NULL,
    active             BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at         DATETIME(6)   NOT NULL,
    CONSTRAINT ck_courses_numbers CHECK (duration_days > 0 AND practical_sessions >= 0 AND fee >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Which instructors teach which course (assigned by the administrator)
CREATE TABLE course_instructors (
    course_id     BIGINT NOT NULL,
    instructor_id BIGINT NOT NULL,
    PRIMARY KEY (course_id, instructor_id),
    CONSTRAINT fk_ci_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE,
    CONSTRAINT fk_ci_instructor FOREIGN KEY (instructor_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE enrollments (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id    BIGINT      NOT NULL,
    course_id     BIGINT      NOT NULL,
    instructor_id BIGINT,
    status        VARCHAR(20) NOT NULL,
    enrolled_at   DATETIME(6) NOT NULL,
    completed_at  DATETIME(6),
    CONSTRAINT fk_enrollments_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_enrollments_course FOREIGN KEY (course_id) REFERENCES courses (id),
    CONSTRAINT fk_enrollments_instructor FOREIGN KEY (instructor_id) REFERENCES users (id),
    CONSTRAINT ck_enrollments_status CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------- Study material + RAG ----------

CREATE TABLE study_documents (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    title             VARCHAR(200) NOT NULL,
    description       VARCHAR(500),
    original_filename VARCHAR(255) NOT NULL,
    stored_filename   VARCHAR(100) NOT NULL,
    size_bytes        BIGINT       NOT NULL,
    page_count        INT          NOT NULL DEFAULT 0,
    chunk_count       INT          NOT NULL DEFAULT 0,
    status            VARCHAR(20)  NOT NULL,
    error_message     VARCHAR(500),
    uploaded_by       BIGINT       NOT NULL,
    uploaded_at       DATETIME(6)  NOT NULL,
    CONSTRAINT uk_documents_stored UNIQUE (stored_filename),
    CONSTRAINT fk_documents_user FOREIGN KEY (uploaded_by) REFERENCES users (id),
    CONSTRAINT ck_documents_status CHECK (status IN ('PROCESSING', 'READY', 'FAILED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- One row per text chunk. The embedding is a 384-dimension float vector (little-endian bytes, unit length).
CREATE TABLE document_chunks (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    document_id BIGINT NOT NULL,
    page_number INT    NOT NULL,
    chunk_index INT    NOT NULL,
    content     TEXT   NOT NULL,
    embedding   BLOB   NOT NULL,
    CONSTRAINT fk_chunks_document FOREIGN KEY (document_id) REFERENCES study_documents (id) ON DELETE CASCADE,
    INDEX ix_chunks_document (document_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE assistant_queries (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT        NOT NULL,
    question    VARCHAR(1000) NOT NULL,
    answer      TEXT          NOT NULL,
    found       BOOLEAN       NOT NULL,
    mode        VARCHAR(20)   NOT NULL,
    top_score   DOUBLE,
    sources     VARCHAR(2000),
    response_ms INT           NOT NULL,
    created_at  DATETIME(6)   NOT NULL,
    CONSTRAINT fk_queries_user FOREIGN KEY (user_id) REFERENCES users (id),
    INDEX ix_queries_user (user_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Retrieval evaluation set (section 4.3.4). No expected document = the assistant should answer "not found".
CREATE TABLE eval_cases (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    question             VARCHAR(500) NOT NULL,
    expected_document_id BIGINT,
    expected_page        INT,
    created_at           DATETIME(6)  NOT NULL,
    CONSTRAINT fk_eval_document FOREIGN KEY (expected_document_id) REFERENCES study_documents (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------- Question bank + mock tests ----------

CREATE TABLE questions (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    text           VARCHAR(500)  NOT NULL,
    option_a       VARCHAR(250)  NOT NULL,
    option_b       VARCHAR(250)  NOT NULL,
    option_c       VARCHAR(250)  NOT NULL,
    option_d       VARCHAR(250)  NOT NULL,
    correct_option CHAR(1)       NOT NULL,
    explanation    VARCHAR(1000),
    topic          VARCHAR(30)   NOT NULL,
    active         BOOLEAN       NOT NULL DEFAULT TRUE,
    created_by     BIGINT        NOT NULL,
    created_at     DATETIME(6)   NOT NULL,
    CONSTRAINT fk_questions_user FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT ck_questions_option CHECK (correct_option IN ('A', 'B', 'C', 'D'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE mock_tests (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    title            VARCHAR(150) NOT NULL,
    description      VARCHAR(500),
    duration_minutes INT          NOT NULL,
    pass_percentage  INT          NOT NULL,
    published        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_by       BIGINT       NOT NULL,
    created_at       DATETIME(6)  NOT NULL,
    CONSTRAINT fk_tests_user FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT ck_tests_numbers CHECK (duration_minutes BETWEEN 1 AND 180 AND pass_percentage BETWEEN 1 AND 100)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE mock_test_questions (
    mock_test_id BIGINT NOT NULL,
    question_id  BIGINT NOT NULL,
    position     INT    NOT NULL,
    PRIMARY KEY (mock_test_id, position),
    CONSTRAINT fk_mtq_test FOREIGN KEY (mock_test_id) REFERENCES mock_tests (id) ON DELETE CASCADE,
    CONSTRAINT fk_mtq_question FOREIGN KEY (question_id) REFERENCES questions (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE test_attempts (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_id      BIGINT       NOT NULL,
    student_id   BIGINT       NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    started_at   DATETIME(6)  NOT NULL,
    deadline     DATETIME(6)  NOT NULL,
    submitted_at DATETIME(6),
    total        INT          NOT NULL,
    score        INT,
    percentage   DECIMAL(5, 2),
    passed       BOOLEAN,
    CONSTRAINT fk_attempts_test FOREIGN KEY (test_id) REFERENCES mock_tests (id),
    CONSTRAINT fk_attempts_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT ck_attempts_status CHECK (status IN ('IN_PROGRESS', 'SUBMITTED')),
    INDEX ix_attempts_student (student_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE attempt_answers (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    attempt_id      BIGINT  NOT NULL,
    question_id     BIGINT  NOT NULL,
    selected_option CHAR(1),
    correct         BOOLEAN NOT NULL,
    CONSTRAINT uk_answers UNIQUE (attempt_id, question_id),
    CONSTRAINT fk_answers_attempt FOREIGN KEY (attempt_id) REFERENCES test_attempts (id) ON DELETE CASCADE,
    CONSTRAINT fk_answers_question FOREIGN KEY (question_id) REFERENCES questions (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------- Practical driving sessions ----------

CREATE TABLE practical_sessions (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    enrollment_id BIGINT       NOT NULL,
    instructor_id BIGINT       NOT NULL,
    start_time    DATETIME(6)  NOT NULL,
    end_time      DATETIME(6)  NOT NULL,
    vehicle       VARCHAR(80),
    location      VARCHAR(150),
    status        VARCHAR(20)  NOT NULL,
    score         INT,
    remarks       VARCHAR(1000),
    created_at    DATETIME(6)  NOT NULL,
    CONSTRAINT fk_sessions_enrollment FOREIGN KEY (enrollment_id) REFERENCES enrollments (id),
    CONSTRAINT fk_sessions_instructor FOREIGN KEY (instructor_id) REFERENCES users (id),
    CONSTRAINT ck_sessions_status CHECK (status IN ('SCHEDULED', 'COMPLETED', 'ABSENT', 'CANCELLED')),
    CONSTRAINT ck_sessions_score CHECK (score IS NULL OR score BETWEEN 0 AND 10),
    CONSTRAINT ck_sessions_time CHECK (end_time > start_time),
    INDEX ix_sessions_instructor (instructor_id, start_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
