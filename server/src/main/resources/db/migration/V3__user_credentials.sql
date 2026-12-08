-- 用户账号密码登录：username 唯一，password_hash 存 BCrypt 散列
ALTER TABLE users
    ADD COLUMN username      VARCHAR(64)  NULL COMMENT '登录账号，唯一' AFTER phone,
    ADD COLUMN password_hash VARCHAR(100) NULL COMMENT 'BCrypt 密码散列，为空表示使用系统默认密码' AFTER username;

ALTER TABLE users
    ADD UNIQUE KEY uk_users_username (username);
