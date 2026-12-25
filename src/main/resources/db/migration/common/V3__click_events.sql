-- One row per visit. No IP address or full user agent is stored.
CREATE TABLE click_events (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    url_id        BIGINT       NOT NULL,
    clicked_at    DATETIME(6)  NOT NULL,
    referrer_host VARCHAR(255) NULL,
    device        VARCHAR(20)  NOT NULL,
    browser       VARCHAR(20)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_click_events_url FOREIGN KEY (url_id) REFERENCES urls (id) ON DELETE CASCADE
);

CREATE INDEX idx_click_events_url_time ON click_events (url_id, clicked_at);
