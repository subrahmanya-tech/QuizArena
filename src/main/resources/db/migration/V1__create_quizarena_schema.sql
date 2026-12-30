CREATE TABLE app_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    email VARCHAR(254) NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(10) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_username UNIQUE (username),
    CONSTRAINT uk_user_email UNIQUE (email),
    CONSTRAINT ck_user_role CHECK (role IN ('ADMIN', 'USER'))
) ENGINE=InnoDB;

CREATE TABLE quiz (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(180) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(80) NOT NULL,
    difficulty VARCHAR(10) NOT NULL,
    duration_minutes INT NOT NULL,
    starts_at TIMESTAMP(6) NOT NULL,
    ends_at TIMESTAMP(6) NOT NULL,
    status VARCHAR(12) NOT NULL,
    created_by_id BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX ix_quiz_status_window (status, starts_at, ends_at),
    INDEX ix_quiz_created_by (created_by_id),
    CONSTRAINT fk_quiz_creator FOREIGN KEY (created_by_id) REFERENCES app_user (id),
    CONSTRAINT ck_quiz_difficulty CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    CONSTRAINT ck_quiz_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED')),
    CONSTRAINT ck_quiz_duration CHECK (duration_minutes > 0),
    CONSTRAINT ck_quiz_dates CHECK (ends_at > starts_at)
) ENGINE=InnoDB;

CREATE TABLE question (
    id BIGINT NOT NULL AUTO_INCREMENT,
    quiz_id BIGINT NOT NULL,
    prompt TEXT NOT NULL,
    marks INT NOT NULL,
    position INT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_question_quiz_position (quiz_id, position),
    UNIQUE KEY uk_question_id_quiz (id, quiz_id),
    CONSTRAINT fk_question_quiz FOREIGN KEY (quiz_id) REFERENCES quiz (id) ON DELETE CASCADE,
    CONSTRAINT ck_question_marks CHECK (marks > 0),
    CONSTRAINT ck_question_position CHECK (position > 0)
) ENGINE=InnoDB;

CREATE TABLE answer_option (
    id BIGINT NOT NULL AUTO_INCREMENT,
    question_id BIGINT NOT NULL,
    text TEXT NOT NULL,
    position INT NOT NULL,
    is_correct BOOLEAN NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_option_question_position (question_id, position),
    UNIQUE KEY uk_option_id_question (id, question_id),
    CONSTRAINT fk_option_question FOREIGN KEY (question_id) REFERENCES question (id) ON DELETE CASCADE,
    CONSTRAINT ck_option_position CHECK (position BETWEEN 1 AND 4)
) ENGINE=InnoDB;

CREATE TABLE quiz_attempt (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    quiz_id BIGINT NOT NULL,
    started_at TIMESTAMP(6) NOT NULL,
    deadline_at TIMESTAMP(6) NOT NULL,
    submitted_at TIMESTAMP(6) NULL,
    status VARCHAR(10) NOT NULL,
    max_score INT NOT NULL,
    score INT NULL,
    correct_count INT NULL,
    incorrect_count INT NULL,
    unanswered_count INT NULL,
    completion_seconds BIGINT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_attempt_user_quiz (user_id, quiz_id),
    UNIQUE KEY uk_attempt_id_quiz (id, quiz_id),
    INDEX ix_attempt_quiz_status_score (quiz_id, status, score),
    INDEX ix_attempt_user_status_submitted (user_id, status, submitted_at),
    CONSTRAINT fk_attempt_user FOREIGN KEY (user_id) REFERENCES app_user (id),
    CONSTRAINT fk_attempt_quiz FOREIGN KEY (quiz_id) REFERENCES quiz (id),
    CONSTRAINT ck_attempt_status CHECK (status IN ('ACTIVE', 'SUBMITTED', 'EXPIRED')),
    CONSTRAINT ck_attempt_max_score CHECK (max_score >= 0),
    CONSTRAINT ck_attempt_score CHECK (score IS NULL OR (score >= 0 AND score <= max_score))
) ENGINE=InnoDB;

CREATE TABLE user_answer (
    id BIGINT NOT NULL AUTO_INCREMENT,
    attempt_id BIGINT NOT NULL,
    quiz_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    selected_option_id BIGINT NULL,
    answered_at TIMESTAMP(6) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_answer_attempt_question (attempt_id, question_id),
    INDEX ix_answer_attempt (attempt_id),
    CONSTRAINT fk_answer_attempt_quiz FOREIGN KEY (attempt_id, quiz_id)
        REFERENCES quiz_attempt (id, quiz_id) ON DELETE CASCADE,
    CONSTRAINT fk_answer_question_quiz FOREIGN KEY (question_id, quiz_id)
        REFERENCES question (id, quiz_id),
    CONSTRAINT fk_answer_selected_question FOREIGN KEY (selected_option_id, question_id)
        REFERENCES answer_option (id, question_id)
) ENGINE=InnoDB;
