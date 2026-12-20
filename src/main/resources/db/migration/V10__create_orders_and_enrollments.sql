CREATE TABLE orders (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT        NOT NULL REFERENCES users(id),
    status           VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    total            NUMERIC(10,2) NOT NULL CHECK (total >= 0),
    currency         VARCHAR(3)    NOT NULL,
    payment_provider VARCHAR(20)   NOT NULL,
    provider_ref     VARCHAR(100),
    created_at       TIMESTAMP     NOT NULL DEFAULT NOW(),
    paid_at          TIMESTAMP
);

CREATE INDEX idx_orders_user ON orders(user_id);

CREATE TABLE order_items (
    id                 BIGSERIAL PRIMARY KEY,
    order_id           BIGINT        NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    course_id          BIGINT        NOT NULL REFERENCES courses(id),
    instructor_id      BIGINT        NOT NULL REFERENCES instructor_profiles(id),
    course_title       VARCHAR(120)  NOT NULL,
    price_paid         NUMERIC(10,2) NOT NULL,
    platform_fee       NUMERIC(10,2) NOT NULL,
    instructor_earning NUMERIC(10,2) NOT NULL
);

CREATE INDEX idx_order_items_order ON order_items(order_id);
CREATE INDEX idx_order_items_course ON order_items(course_id);
CREATE INDEX idx_order_items_instructor ON order_items(instructor_id);

CREATE TABLE enrollments (
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT      NOT NULL REFERENCES users(id),
    course_id     BIGINT      NOT NULL REFERENCES courses(id),
    order_item_id BIGINT REFERENCES order_items(id),
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    enrolled_at   TIMESTAMP   NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, course_id)
);

CREATE INDEX idx_enrollments_course ON enrollments(course_id);