-- System 1 (map) schema. All text is utf8mb4 for Vietnamese.

CREATE TABLE province (
    code        VARCHAR(8)   NOT NULL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    city        BIT          NOT NULL,
    center_lat  DOUBLE       NOT NULL,
    center_lng  DOUBLE       NOT NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE app_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email         VARCHAR(190) NULL,
    phone         VARCHAR(20)  NULL,
    display_name  VARCHAR(100) NOT NULL,
    fcm_token     VARCHAR(255) NULL,
    created_at    DATETIME(6)  NOT NULL,
    last_login_at DATETIME(6)  NULL,
    CONSTRAINT ux_app_user_email UNIQUE (email),
    CONSTRAINT ux_app_user_phone UNIQUE (phone)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE place (
    id                 BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    public_id          VARCHAR(16)  NOT NULL,
    name               VARCHAR(200) NOT NULL,
    name_normalized    VARCHAR(200) NOT NULL,
    category           VARCHAR(50)  NOT NULL,
    phone              VARCHAR(20)  NULL,
    website            VARCHAR(255) NULL,
    lat                DOUBLE       NOT NULL,
    lng                DOUBLE       NOT NULL,
    house_number       VARCHAR(30)  NULL,
    street             VARCHAR(150) NULL,
    ward_name          VARCHAR(100) NULL,
    province_code      VARCHAR(8)   NOT NULL,
    country            VARCHAR(50)  NOT NULL,
    opening_hours      TEXT         NULL,
    status             VARCHAR(24)  NOT NULL,
    visibility         VARCHAR(16)  NOT NULL,
    created_by_user_id BIGINT       NULL,
    version            BIGINT       NOT NULL,
    created_at         DATETIME(6)  NOT NULL,
    updated_at         DATETIME(6)  NOT NULL,
    CONSTRAINT ux_place_public_id UNIQUE (public_id),
    CONSTRAINT fk_place_province FOREIGN KEY (province_code) REFERENCES province (code),
    CONSTRAINT fk_place_creator FOREIGN KEY (created_by_user_id) REFERENCES app_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
CREATE INDEX ix_place_lat_lng ON place (lat, lng);
CREATE INDEX ix_place_province ON place (province_code);
CREATE INDEX ix_place_name_norm ON place (name_normalized);
CREATE INDEX ix_place_visibility ON place (visibility);

-- Full snapshot after every change, so a Super Admin can restore any version.
CREATE TABLE place_revision (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    place_id      BIGINT       NOT NULL,
    place_version BIGINT       NOT NULL,
    snapshot      TEXT         NOT NULL,
    reason        VARCHAR(50)  NOT NULL,
    changed_by    VARCHAR(100) NULL,
    created_at    DATETIME(6)  NOT NULL,
    CONSTRAINT fk_revision_place FOREIGN KEY (place_id) REFERENCES place (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
CREATE INDEX ix_revision_place ON place_revision (place_id, place_version);

CREATE TABLE review (
    id         BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    place_id   BIGINT        NOT NULL,
    user_id    BIGINT        NOT NULL,
    rating     INT           NOT NULL,
    text       VARCHAR(2000) NULL,
    visibility VARCHAR(16)   NOT NULL,
    created_at DATETIME(6)   NOT NULL,
    CONSTRAINT fk_review_place FOREIGN KEY (place_id) REFERENCES place (id),
    CONSTRAINT fk_review_user FOREIGN KEY (user_id) REFERENCES app_user (id),
    CONSTRAINT ck_review_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
CREATE INDEX ix_review_place ON review (place_id, visibility);

CREATE TABLE edit_suggestion (
    id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    place_id   BIGINT      NOT NULL,
    user_id    BIGINT      NOT NULL,
    changes    TEXT        NOT NULL,
    status     VARCHAR(16) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_suggestion_place FOREIGN KEY (place_id) REFERENCES place (id),
    CONSTRAINT fk_suggestion_user FOREIGN KEY (user_id) REFERENCES app_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
CREATE INDEX ix_suggestion_place ON edit_suggestion (place_id, status);

-- Images and short videos in MinIO. Attached to one place, review or suggestion.
CREATE TABLE media (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    object_key    VARCHAR(255) NOT NULL,
    content_type  VARCHAR(50)  NOT NULL,
    size_bytes    BIGINT       NOT NULL,
    kind          VARCHAR(8)   NOT NULL,
    owner_user_id BIGINT       NOT NULL,
    place_id      BIGINT       NULL,
    review_id     BIGINT       NULL,
    suggestion_id BIGINT       NULL,
    status        VARCHAR(16)  NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    CONSTRAINT ux_media_object_key UNIQUE (object_key),
    CONSTRAINT fk_media_owner FOREIGN KEY (owner_user_id) REFERENCES app_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
CREATE INDEX ix_media_place ON media (place_id);
CREATE INDEX ix_media_review ON media (review_id);
CREATE INDEX ix_media_suggestion ON media (suggestion_id);

-- Events for system 2, written in the same transaction as the change they describe.
CREATE TABLE outbox_event (
    id             BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_type     VARCHAR(40) NOT NULL,
    aggregate_type VARCHAR(20) NOT NULL,
    aggregate_id   BIGINT      NOT NULL,
    payload        TEXT        NOT NULL,
    status         VARCHAR(8)  NOT NULL,
    attempts       INT         NOT NULL,
    last_error     VARCHAR(500) NULL,
    created_at     DATETIME(6) NOT NULL,
    sent_at        DATETIME(6) NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
CREATE INDEX ix_outbox_status ON outbox_event (status, id);
