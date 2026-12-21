CREATE TABLE lesson_progress (
    id               BIGSERIAL PRIMARY KEY,
    enrollment_id    BIGINT    NOT NULL REFERENCES enrollments(id) ON DELETE CASCADE,
    lesson_id        BIGINT    NOT NULL REFERENCES lessons(id) ON DELETE CASCADE,
    completed        BOOLEAN   NOT NULL DEFAULT FALSE,
    position_seconds INTEGER   NOT NULL DEFAULT 0 CHECK (position_seconds >= 0),
    completed_at     TIMESTAMP,
    updated_at       TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (enrollment_id, lesson_id)
);

CREATE INDEX idx_lesson_progress_enrollment ON lesson_progress(enrollment_id);
CREATE INDEX idx_lesson_progress_lesson ON lesson_progress(lesson_id);

ALTER TABLE enrollments
    ADD COLUMN last_lesson_id    BIGINT REFERENCES lessons(id) ON DELETE SET NULL,
    ADD COLUMN last_accessed_at  TIMESTAMP,
    ADD COLUMN completed_at      TIMESTAMP;