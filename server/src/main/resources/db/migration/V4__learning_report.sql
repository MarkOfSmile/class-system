-- 教材音频作业 · 发音错词标注 · 听读背周报（P1）
-- 设计基线见 docs/LEARNING_REPORT_PLAN.md 第七节

CREATE TABLE textbooks
(
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(128) NOT NULL COMMENT '教材名称，用户自定义',
    publisher   VARCHAR(64)  DEFAULT NULL,
    grade       VARCHAR(32)  DEFAULT NULL,
    term        VARCHAR(16)  DEFAULT NULL COMMENT '上/下',
    status      VARCHAR(20)  NOT NULL DEFAULT 'active',
    created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_textbooks_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '教材';

CREATE TABLE textbook_units
(
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    textbook_id BIGINT      NOT NULL,
    title       VARCHAR(128) NOT NULL,
    page_from   VARCHAR(16) DEFAULT NULL,
    page_to     VARCHAR(16) DEFAULT NULL,
    sort_no     INT         NOT NULL DEFAULT 0,
    status      VARCHAR(20) NOT NULL DEFAULT 'active',
    PRIMARY KEY (id),
    KEY idx_tu_book (textbook_id, sort_no),
    CONSTRAINT fk_tu_book FOREIGN KEY (textbook_id) REFERENCES textbooks (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '教材单元/章节';

CREATE TABLE textbook_audio
(
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    unit_id      BIGINT       NOT NULL,
    title        VARCHAR(128) NOT NULL,
    audio_url    VARCHAR(512) NOT NULL,
    duration_sec INT          DEFAULT NULL,
    skill        VARCHAR(16)  NOT NULL COMMENT 'LISTEN/SPEAK/READ/WRITE/RECITE',
    page_ref     VARCHAR(32)  DEFAULT NULL,
    transcript   TEXT         DEFAULT NULL COMMENT '原文/脚本，错词点选来源',
    sort_no      INT          NOT NULL DEFAULT 0,
    status       VARCHAR(20)  NOT NULL DEFAULT 'active',
    created_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_ta_unit (unit_id, skill),
    CONSTRAINT fk_ta_unit FOREIGN KEY (unit_id) REFERENCES textbook_units (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '教材配套音频';

CREATE TABLE pronunciation_issues
(
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    record_id   BIGINT       NOT NULL,
    word        VARCHAR(128) NOT NULL COMMENT '错词/漏词片段',
    issue_type  VARCHAR(20)  NOT NULL DEFAULT 'MISREAD' COMMENT 'MISREAD/MISSING/EXTRA/PRONUNCIATION',
    suggestion  VARCHAR(255) DEFAULT NULL,
    created_by  BIGINT       NOT NULL,
    is_read     TINYINT      NOT NULL DEFAULT 0,
    created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_pi_record (record_id),
    KEY idx_pi_word (word),
    CONSTRAINT fk_pi_record FOREIGN KEY (record_id) REFERENCES checkin_records (id) ON DELETE CASCADE,
    CONSTRAINT fk_pi_creator FOREIGN KEY (created_by) REFERENCES users (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '发音错词标注';

CREATE TABLE weekly_reports
(
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    class_id      BIGINT       NOT NULL,
    week_start    DATE         NOT NULL COMMENT '周一',
    week_end      DATE         NOT NULL COMMENT '周日',
    title         VARCHAR(128) DEFAULT NULL,
    status        VARCHAR(16)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/FINAL',
    draft_at      DATETIME(3)  DEFAULT NULL,
    final_at      DATETIME(3)  DEFAULT NULL,
    final_by      BIGINT       DEFAULT NULL,
    reopened_at   DATETIME(3)  DEFAULT NULL,
    reopened_by   BIGINT       DEFAULT NULL,
    reopen_count  INT          NOT NULL DEFAULT 0,
    summary       TEXT         DEFAULT NULL,
    created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_report_week (class_id, week_start),
    KEY idx_report_status (status, week_start),
    CONSTRAINT fk_report_class FOREIGN KEY (class_id) REFERENCES classes (id) ON DELETE CASCADE,
    CONSTRAINT fk_report_finalby FOREIGN KEY (final_by) REFERENCES users (id),
    CONSTRAINT fk_report_reopenby FOREIGN KEY (reopened_by) REFERENCES users (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '听读背周报';

CREATE TABLE weekly_report_items
(
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    report_id      BIGINT       NOT NULL,
    student_id     BIGINT       NOT NULL,
    listen_result  VARCHAR(8)   DEFAULT NULL COMMENT '✓/✗/空',
    read_result    VARCHAR(8)   DEFAULT NULL,
    recite_result  VARCHAR(8)   DEFAULT NULL,
    listen_note    VARCHAR(500) DEFAULT NULL,
    read_note      VARCHAR(500) DEFAULT NULL,
    recite_note    VARCHAR(500) DEFAULT NULL,
    rank_no        INT          DEFAULT NULL,
    is_manual      TINYINT      NOT NULL DEFAULT 0 COMMENT '老师改判标记，刷新时不覆盖',
    PRIMARY KEY (id),
    UNIQUE KEY uk_report_item (report_id, student_id),
    KEY idx_ri_report (report_id),
    CONSTRAINT fk_ri_report FOREIGN KEY (report_id) REFERENCES weekly_reports (id) ON DELETE CASCADE,
    CONSTRAINT fk_ri_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '周报学生明细';

-- 现有表扩展：作业与打卡任务关联教材音频 + 技能类型
ALTER TABLE homework
    ADD COLUMN textbook_audio_id BIGINT DEFAULT NULL COMMENT '发布作业选的教材音频',
    ADD COLUMN skill VARCHAR(16) DEFAULT NULL COMMENT 'LISTEN/SPEAK/READ/WRITE/RECITE';

ALTER TABLE checkin_tasks
    ADD COLUMN textbook_audio_id BIGINT DEFAULT NULL,
    ADD COLUMN skill VARCHAR(16) DEFAULT NULL,
    ADD COLUMN page_ref VARCHAR(32) DEFAULT NULL COMMENT '如 P51-57 / PB Let''s talk';

-- 学生录音转写：一期人工录入，二期 ASR 回填，表结构不变
ALTER TABLE checkin_records
    ADD COLUMN transcript TEXT DEFAULT NULL,
    ADD COLUMN duration_sec INT DEFAULT NULL,
    ADD COLUMN recognize_status VARCHAR(16) DEFAULT 'MANUAL' COMMENT 'MANUAL/PENDING/DONE';
