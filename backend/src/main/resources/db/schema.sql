-- OpenPath MySQL Schema (aligned with ARCHITECTURE.md)

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL,
    preferred_language VARCHAR(16) NULL,
    reminder_opt_in BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email)
);

CREATE TABLE IF NOT EXISTS learning_resources (
    id BIGINT NOT NULL AUTO_INCREMENT,
    contributor_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    topic VARCHAR(120) NOT NULL,
    language VARCHAR(16) NOT NULL,
    level VARCHAR(32) NOT NULL,
    format VARCHAR(32) NOT NULL,
    duration_minutes INT NOT NULL,
    url VARCHAR(1024) NOT NULL,
    storage_key VARCHAR(255) NULL,
    original_filename VARCHAR(255) NULL,
    content_type VARCHAR(160) NULL,
    uploaded_file BOOLEAN NOT NULL DEFAULT FALSE,
    file_size_mb DECIMAL(8, 2) NULL,
    low_bandwidth BOOLEAN NOT NULL DEFAULT FALSE,
    accessibility_attrs JSON NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_resource_discovery (status, language, level, format, low_bandwidth),
    CONSTRAINT fk_resource_contributor FOREIGN KEY (contributor_id) REFERENCES users (id)
);

CREATE TABLE IF NOT EXISTS accessibility_reviews (
    id BIGINT NOT NULL AUTO_INCREMENT,
    resource_id BIGINT NOT NULL,
    reviewer_id BIGINT NOT NULL,
    checklist_json JSON NOT NULL,
    decision VARCHAR(32) NOT NULL,
    comments TEXT NULL,
    reviewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_review_resource (resource_id),
    CONSTRAINT fk_review_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id),
    CONSTRAINT fk_review_reviewer FOREIGN KEY (reviewer_id) REFERENCES users (id)
);

CREATE TABLE IF NOT EXISTS learning_paths (
    id BIGINT NOT NULL AUTO_INCREMENT,
    creator_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_path_creator FOREIGN KEY (creator_id) REFERENCES users (id)
);

CREATE TABLE IF NOT EXISTS path_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    path_id BIGINT NOT NULL,
    resource_id BIGINT NOT NULL,
    sequence_no INT NOT NULL,
    prerequisite_item_id BIGINT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_path_item_sequence (path_id, sequence_no),
    CONSTRAINT fk_path_item_path FOREIGN KEY (path_id) REFERENCES learning_paths (id),
    CONSTRAINT fk_path_item_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id),
    CONSTRAINT fk_path_item_prerequisite FOREIGN KEY (prerequisite_item_id) REFERENCES path_items (id)
);

CREATE TABLE IF NOT EXISTS enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    path_id BIGINT NOT NULL,
    learner_id BIGINT NOT NULL,
    enrolled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    PRIMARY KEY (id),
    UNIQUE KEY uk_enrollment_path_learner (path_id, learner_id),
    CONSTRAINT fk_enrollment_path FOREIGN KEY (path_id) REFERENCES learning_paths (id),
    CONSTRAINT fk_enrollment_learner FOREIGN KEY (learner_id) REFERENCES users (id)
);

CREATE TABLE IF NOT EXISTS progress (
    id BIGINT NOT NULL AUTO_INCREMENT,
    enrollment_id BIGINT NOT NULL,
    path_item_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'NOT_STARTED',
    completed_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_progress_enrollment_item (enrollment_id, path_item_id),
    CONSTRAINT fk_progress_enrollment FOREIGN KEY (enrollment_id) REFERENCES enrollments (id),
    CONSTRAINT fk_progress_path_item FOREIGN KEY (path_item_id) REFERENCES path_items (id)
);

CREATE TABLE IF NOT EXISTS bookmarks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    learner_id BIGINT NOT NULL,
    resource_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_bookmark_learner_resource (learner_id, resource_id),
    CONSTRAINT fk_bookmark_learner FOREIGN KEY (learner_id) REFERENCES users (id),
    CONSTRAINT fk_bookmark_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id)
);

CREATE TABLE IF NOT EXISTS resource_view_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    resource_id BIGINT NOT NULL,
    user_id BIGINT NULL,
    viewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_view_event_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id),
    CONSTRAINT fk_view_event_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    type VARCHAR(120) NOT NULL,
    message VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    INDEX idx_notifications_user_read (user_id, read_at),
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users (id)
);
