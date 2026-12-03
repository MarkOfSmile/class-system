ALTER TABLE homework
    ADD COLUMN review_comment VARCHAR(1000) NULL,
    ADD COLUMN reviewed_by BIGINT NULL,
    ADD COLUMN reviewed_at DATETIME(3) NULL;
