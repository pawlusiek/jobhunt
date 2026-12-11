CREATE TABLE candidate (
    id          UUID         PRIMARY KEY,
    email       VARCHAR(320) NOT NULL,
    full_name   VARCHAR(200) NOT NULL,
    headline    VARCHAR(220),
    created_at  TIMESTAMPTZ  NOT NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_candidate_email UNIQUE (email)
);
