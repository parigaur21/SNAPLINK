-- MySQL only: H2, used by the tests, already compares text case-sensitively.
-- MySQL compares text case-insensitively by default, which would make the
-- Base62 codes "abC" and "ABc" clash. A binary collation keeps all 62 symbols distinct.
ALTER TABLE urls MODIFY COLUMN short_code VARCHAR(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL;
ALTER TABLE urls MODIFY COLUMN custom_alias VARCHAR(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NULL;
