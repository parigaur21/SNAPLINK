-- Matches the schema Hibernate generated before Flyway was introduced, so
-- existing databases can be baselined at version 1 and only run V2 onwards.
CREATE TABLE users (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6)  NOT NULL,
    email      VARCHAR(255) NOT NULL,
    name       VARCHAR(255) NOT NULL,
    password   VARCHAR(255) NOT NULL,
    role       ENUM ('ROLE_ADMIN', 'ROLE_USER') NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE urls (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    active       BIT           NOT NULL,
    click_count  INT           NOT NULL,
    created_at   DATETIME(6)   NOT NULL,
    custom_alias VARCHAR(50)   NULL,
    expires_at   DATETIME(6)   NULL,
    original_url VARCHAR(2048) NOT NULL,
    short_code   VARCHAR(10)   NOT NULL,
    user_id      BIGINT        NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_urls_short_code UNIQUE (short_code),
    CONSTRAINT uk_urls_custom_alias UNIQUE (custom_alias),
    CONSTRAINT fk_urls_user FOREIGN KEY (user_id) REFERENCES users (id)
);
