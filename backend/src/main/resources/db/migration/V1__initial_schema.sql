CREATE TABLE users (
    id                       UUID PRIMARY KEY,
    name                     VARCHAR(100) NOT NULL,
    email                    VARCHAR(254) NOT NULL,
    password_hash            VARCHAR(100) NOT NULL,
    role                     VARCHAR(20)  NOT NULL CHECK (role IN ('CITIZEN','AGENT','ADMIN')),
    active                   BOOLEAN      NOT NULL DEFAULT TRUE,
    token_version            INTEGER      NOT NULL DEFAULT 0,
    purpose_term_version     VARCHAR(30),
    purpose_term_accepted_at TIMESTAMPTZ,
    created_at               TIMESTAMPTZ  NOT NULL,
    updated_at               TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE regions (
    id      UUID PRIMARY KEY,
    name    VARCHAR(80)      NOT NULL,
    lat_min DOUBLE PRECISION NOT NULL,
    lat_max DOUBLE PRECISION NOT NULL,
    lon_min DOUBLE PRECISION NOT NULL,
    lon_max DOUBLE PRECISION NOT NULL,
    CONSTRAINT uk_regions_name UNIQUE (name)
);

CREATE TABLE reports (
    id          UUID PRIMARY KEY,
    public_id   UUID             NOT NULL,
    user_id     UUID             NOT NULL REFERENCES users(id),
    region_id   UUID             NOT NULL REFERENCES regions(id),
    description VARCHAR(1000)    NOT NULL,
    latitude    DOUBLE PRECISION NOT NULL,
    longitude   DOUBLE PRECISION NOT NULL,
    status      VARCHAR(30)      NOT NULL
        CHECK (status IN ('REGISTERED','UNDER_REVIEW','IN_PROGRESS','RESOLVED','DISMISSED')),
    photo_key   VARCHAR(100)     NOT NULL,
    created_at  TIMESTAMPTZ      NOT NULL,
    updated_at  TIMESTAMPTZ      NOT NULL,
    version     BIGINT           NOT NULL DEFAULT 0,
    CONSTRAINT uk_reports_public_id UNIQUE (public_id)
);
CREATE INDEX ix_reports_user_created   ON reports (user_id, created_at DESC);
CREATE INDEX ix_reports_region_created ON reports (region_id, created_at DESC);
CREATE INDEX ix_reports_status_created ON reports (status, created_at DESC);

CREATE TABLE status_history (
    id             UUID PRIMARY KEY,
    report_id      UUID         NOT NULL REFERENCES reports(id),
    previous_status VARCHAR(30) NOT NULL,
    new_status     VARCHAR(30)  NOT NULL,
    responsible_id UUID         NOT NULL REFERENCES users(id),
    note           VARCHAR(500) NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL
);
CREATE INDEX ix_status_history_report ON status_history (report_id, created_at);
