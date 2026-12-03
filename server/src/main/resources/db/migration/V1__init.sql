-- 班级小管家 · 初始化 Schema（MySQL 8.4 / utf8mb4）
-- 所有表统一 InnoDB + utf8mb4_unicode_ci；时间字段使用 DATETIME(3)，日期使用 DATE。

CREATE TABLE users
(
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    openid       VARCHAR(64)  DEFAULT NULL COMMENT '微信 openid',
    phone        VARCHAR(20)  DEFAULT NULL,
    display_name VARCHAR(64)  NOT NULL,
    role         ENUM('ADMIN', 'TEACHER', 'ASSISTANT', 'STUDENT') NOT NULL DEFAULT 'STUDENT',
    status       VARCHAR(20)  NOT NULL DEFAULT 'active',
    created_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_openid (openid),
    UNIQUE KEY uk_users_phone (phone)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '用户（管理员/老师/助教/学生）';

CREATE TABLE classes
(
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(128) NOT NULL,
    school_name VARCHAR(128) DEFAULT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'active',
    created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_classes_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '班级';

CREATE TABLE class_members
(
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    class_id      BIGINT      NOT NULL,
    user_id       BIGINT      NOT NULL,
    role_in_class VARCHAR(20) NOT NULL COMMENT 'ADMIN/TEACHER/ASSISTANT/STUDENT',
    status        VARCHAR(20) NOT NULL DEFAULT 'active',
    PRIMARY KEY (id),
    UNIQUE KEY uk_class_member (class_id, user_id),
    KEY idx_cm_user (user_id),
    CONSTRAINT fk_cm_class FOREIGN KEY (class_id) REFERENCES classes (id) ON DELETE CASCADE,
    CONSTRAINT fk_cm_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '班级成员';

CREATE TABLE students
(
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    user_id        BIGINT      NOT NULL,
    class_id       BIGINT      NOT NULL,
    student_no     VARCHAR(32) DEFAULT NULL,
    parent_openids JSON        NULL COMMENT '家长 openid 列表',
    status         VARCHAR(20) NOT NULL DEFAULT 'active',
    PRIMARY KEY (id),
    UNIQUE KEY uk_students_user (user_id),
    KEY idx_students_class (class_id),
    CONSTRAINT fk_students_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_students_class FOREIGN KEY (class_id) REFERENCES classes (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '学生档案';

CREATE TABLE homework
(
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    class_id    BIGINT       NOT NULL,
    creator_id  BIGINT       NOT NULL,
    title       VARCHAR(200) NOT NULL,
    subject     VARCHAR(64)  DEFAULT NULL,
    content     TEXT,
    deadline_at DATETIME(3)  DEFAULT NULL,
    submit_type VARCHAR(32)  NOT NULL DEFAULT 'text_image',
    status      VARCHAR(32)  NOT NULL DEFAULT 'published' COMMENT 'published/pending_approval/draft/closed',
    created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_homework_class (class_id),
    KEY idx_homework_status (status),
    CONSTRAINT fk_homework_class FOREIGN KEY (class_id) REFERENCES classes (id) ON DELETE CASCADE,
    CONSTRAINT fk_homework_creator FOREIGN KEY (creator_id) REFERENCES users (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '作业';

CREATE TABLE homework_submissions
(
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    homework_id  BIGINT      NOT NULL,
    student_id   BIGINT      NOT NULL,
    content      TEXT,
    image_urls   JSON        NULL,
    status       VARCHAR(32) NOT NULL DEFAULT 'submitted' COMMENT 'submitted/graded',
    grade        VARCHAR(32) DEFAULT NULL,
    comment      TEXT,
    graded_by    BIGINT      DEFAULT NULL,
    submitted_at DATETIME(3) DEFAULT NULL,
    graded_at    DATETIME(3) DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_hw_submission (homework_id, student_id),
    KEY idx_hws_student (student_id),
    CONSTRAINT fk_hws_homework FOREIGN KEY (homework_id) REFERENCES homework (id) ON DELETE CASCADE,
    CONSTRAINT fk_hws_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE CASCADE,
    CONSTRAINT fk_hws_grader FOREIGN KEY (graded_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '作业提交与批改';

CREATE TABLE checkin_tasks
(
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    class_id    BIGINT       NOT NULL,
    creator_id  BIGINT       NOT NULL,
    title       VARCHAR(200) NOT NULL,
    task_type   VARCHAR(32)  NOT NULL DEFAULT 'reading',
    requirement TEXT,
    submit_type VARCHAR(32)  NOT NULL DEFAULT 'audio',
    cycle       VARCHAR(32)  NOT NULL DEFAULT 'DAILY' COMMENT 'DAILY/WEEKLY',
    status      VARCHAR(20)  NOT NULL DEFAULT 'active',
    created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_task_class (class_id),
    CONSTRAINT fk_task_class FOREIGN KEY (class_id) REFERENCES classes (id) ON DELETE CASCADE,
    CONSTRAINT fk_task_creator FOREIGN KEY (creator_id) REFERENCES users (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '打卡任务';

CREATE TABLE checkin_records
(
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    task_id          BIGINT       NOT NULL,
    student_id       BIGINT       NOT NULL,
    checkin_date     DATE         NOT NULL,
    audio_url        VARCHAR(512) DEFAULT NULL,
    image_urls       JSON         NULL,
    note             TEXT,
    parent_record_id BIGINT       DEFAULT NULL COMMENT '重录时指向上一轮记录',
    `round`          INT          NOT NULL DEFAULT 1 COMMENT '第几轮，最多 3 轮',
    status           VARCHAR(20)  NOT NULL DEFAULT 'submitted' COMMENT 'submitted/superseded',
    created_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_checkin_record (task_id, student_id, checkin_date, `round`),
    KEY idx_cr_task_date (task_id, checkin_date),
    KEY idx_cr_student (student_id),
    CONSTRAINT fk_cr_task FOREIGN KEY (task_id) REFERENCES checkin_tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_cr_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE CASCADE,
    CONSTRAINT fk_cr_parent FOREIGN KEY (parent_record_id) REFERENCES checkin_records (id) ON DELETE SET NULL
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '打卡记录（含重录链）';

CREATE TABLE pronunciation_corrections
(
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    record_id    BIGINT       NOT NULL,
    corrector_id BIGINT       NOT NULL,
    audio_url    VARCHAR(512) DEFAULT NULL,
    tip          TEXT,
    `round`      INT          NOT NULL DEFAULT 1,
    is_read      TINYINT      NOT NULL DEFAULT 0,
    created_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_pc_record (record_id),
    CONSTRAINT fk_pc_record FOREIGN KEY (record_id) REFERENCES checkin_records (id) ON DELETE CASCADE,
    CONSTRAINT fk_pc_corrector FOREIGN KEY (corrector_id) REFERENCES users (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '发音纠正';

CREATE TABLE notifications
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL,
    type       VARCHAR(32)  NOT NULL,
    title      VARCHAR(200) NOT NULL,
    content    TEXT,
    is_read    TINYINT      NOT NULL DEFAULT 0,
    created_at DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_notification_user (user_id, created_at),
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '站内通知';
