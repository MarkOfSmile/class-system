package com.zmy.classbuddy.security;

import com.zmy.classbuddy.entity.UserRole;

/** 由 JWT 解析出的当前登录用户，作为 Authentication 的 principal。 */
public record AuthUser(Long id, UserRole role, String displayName) {
}
