-- Additive MySQL 8 / MariaDB schema. Apply once BEFORE starting with ddl-auto=validate.
-- This project does not use Flyway: this script is NOT automatically executed.
-- Existing users and staff_users tables must already exist. Do not run over partially created course tables.
CREATE TABLE courses (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    slug VARCHAR(180) NOT NULL,
    description TEXT,
    instructor_name VARCHAR(150),
    thumbnail_url VARCHAR(2048),
    category VARCHAR(100),
    published BOOLEAN NOT NULL DEFAULT FALSE,
    is_paid BOOLEAN NOT NULL DEFAULT FALSE,
    price DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    visibility_level ENUM('PUBLIC','RESTRICTED','PRIVATE') NOT NULL DEFAULT 'PUBLIC',
    created_by_user_id BIGINT,
    created_by_staff_user_id BIGINT,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_course_slug UNIQUE (slug),
    CONSTRAINT fk_course_creator_user FOREIGN KEY (created_by_user_id) REFERENCES users(id),
    CONSTRAINT fk_course_creator_staff FOREIGN KEY (created_by_staff_user_id) REFERENCES staff_users(id),
    CONSTRAINT ck_course_creator CHECK ((created_by_user_id IS NULL) <> (created_by_staff_user_id IS NULL)),
    CONSTRAINT ck_course_price CHECK (price >= 0),
    INDEX idx_course_discovery (published, visibility_level, category)
);
CREATE TABLE course_lessons (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    course_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    sequence_order INT NOT NULL,
    video_url VARCHAR(2048) NOT NULL,
    duration_minutes INT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_course_lesson_sequence UNIQUE (course_id, sequence_order),
    CONSTRAINT fk_lesson_course FOREIGN KEY (course_id) REFERENCES courses(id)
);
CREATE TABLE course_access_permissions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    course_id BIGINT NOT NULL,
    target_user_id BIGINT NOT NULL,
    assigned_by_user_id BIGINT,
    assigned_by_staff_user_id BIGINT,
    assigned_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_course_target UNIQUE (course_id, target_user_id),
    CONSTRAINT fk_permission_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_permission_target FOREIGN KEY (target_user_id) REFERENCES users(id),
    CONSTRAINT fk_permission_assigner_user FOREIGN KEY (assigned_by_user_id) REFERENCES users(id),
    CONSTRAINT fk_permission_assigner_staff FOREIGN KEY (assigned_by_staff_user_id) REFERENCES staff_users(id),
    CONSTRAINT ck_permission_assigner CHECK ((assigned_by_user_id IS NULL) <> (assigned_by_staff_user_id IS NULL)),
    INDEX idx_permission_target (target_user_id, course_id)
);
CREATE TABLE user_course_enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    progress_percentage INT NOT NULL DEFAULT 0,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    payment_status ENUM('FREE','PENDING_PAYMENT','PAID') NOT NULL DEFAULT 'FREE',
    enrolled_at DATETIME(6) NOT NULL,
    last_accessed_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_user_course_enrollment UNIQUE (user_id, course_id),
    CONSTRAINT fk_enrollment_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_enrollment_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT ck_enrollment_progress CHECK (progress_percentage BETWEEN 0 AND 100)
);
CREATE TABLE course_lesson_progress (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    enrollment_id BIGINT NOT NULL,
    lesson_id BIGINT NOT NULL,
    completion_percentage INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_enrollment_lesson UNIQUE (enrollment_id, lesson_id),
    CONSTRAINT fk_progress_enrollment FOREIGN KEY (enrollment_id) REFERENCES user_course_enrollments(id),
    CONSTRAINT fk_progress_lesson FOREIGN KEY (lesson_id) REFERENCES course_lessons(id),
    CONSTRAINT ck_lesson_progress CHECK (completion_percentage BETWEEN 0 AND 100)
);
CREATE TABLE mentor_venture_assignments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    mentor_user_id BIGINT NOT NULL,
    venture_user_id BIGINT NOT NULL,
    assigned_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_mentor_venture UNIQUE (mentor_user_id, venture_user_id),
    CONSTRAINT fk_mentorship_mentor FOREIGN KEY (mentor_user_id) REFERENCES users(id),
    CONSTRAINT fk_mentorship_venture FOREIGN KEY (venture_user_id) REFERENCES users(id)
);
