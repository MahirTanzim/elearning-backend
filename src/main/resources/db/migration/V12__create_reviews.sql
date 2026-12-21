CREATE TABLE course_reviews (
    id         BIGSERIAL PRIMARY KEY,
    course_id  BIGINT    NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    user_id    BIGINT    NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating     INTEGER   NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment    VARCHAR(2000),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (course_id, user_id)
);

CREATE INDEX idx_course_reviews_course ON course_reviews(course_id, created_at DESC);

CREATE TABLE instructor_reviews (
    id            BIGSERIAL PRIMARY KEY,
    instructor_id BIGINT    NOT NULL REFERENCES instructor_profiles(id) ON DELETE CASCADE,
    user_id       BIGINT    NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating        INTEGER   NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment       VARCHAR(2000),
    created_at    TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (instructor_id, user_id)
);

CREATE INDEX idx_instructor_reviews_instructor ON instructor_reviews(instructor_id, created_at DESC);

ALTER TABLE courses
    ADD COLUMN avg_rating   NUMERIC(3,2) NOT NULL DEFAULT 0,
    ADD COLUMN rating_count INTEGER      NOT NULL DEFAULT 0;

ALTER TABLE instructor_profiles
    ADD COLUMN avg_rating   NUMERIC(3,2) NOT NULL DEFAULT 0,
    ADD COLUMN rating_count INTEGER      NOT NULL DEFAULT 0;