package com.zmy.classbuddy.security;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.entity.ClassEntity;
import com.zmy.classbuddy.entity.ClassMemberEntity;
import com.zmy.classbuddy.entity.ClassRole;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.mapper.ClassMemberMapper;
import com.zmy.classbuddy.mapper.ClassMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** 集中处理角色与班级数据权限，避免各 Service 各自实现。 */
@Component
public class AccessControl {

    private final ClassMapper classMapper;
    private final ClassMemberMapper classMemberMapper;

    public AccessControl(ClassMapper classMapper, ClassMemberMapper classMemberMapper) {
        this.classMapper = classMapper;
        this.classMemberMapper = classMemberMapper;
    }

    public Set<Long> accessibleClassIds(AuthUser user) {
        if (user.role() == UserRole.ADMIN) {
            return classMapper.selectAll().stream()
                    .map(ClassEntity::getId)
                    .collect(Collectors.toSet());
        }
        return classMemberMapper.findActiveByUser(user.id(), Status.ACTIVE).stream()
                .map(ClassMemberEntity::getClassId)
                .collect(Collectors.toSet());
    }

    public void requireClassAccess(AuthUser user, Long classId) {
        if (!accessibleClassIds(user).contains(classId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "无权访问该班级");
        }
    }

    public void requireAdmin(AuthUser user) {
        if (user.role() != UserRole.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅管理员可执行该操作");
        }
    }

    public void requireStaff(AuthUser user) {
        if (user.role() == UserRole.STUDENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅老师/助教/管理员可执行该操作");
        }
    }

    /** 班级管理权限：管理员全局可管，其余须为本班老师/助教。 */
    public void requireClassManager(AuthUser user, Long classId) {
        if (user.role() == UserRole.ADMIN) {
            return;
        }
        if (user.role() == UserRole.STUDENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "学生无权管理班级内容");
        }
        ClassMemberEntity membership = classMemberMapper
                .findActiveByClassAndUser(classId, user.id(), Status.ACTIVE)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "不是该班级的成员，无法管理"));
        String roleInClass = membership.getRoleInClass();
        if (roleInClass == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "班级角色缺失");
        }
        ClassRole role;
        try {
            role = ClassRole.valueOf(roleInClass.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.FORBIDDEN, "班级角色非法：" + roleInClass);
        }
        if (role != ClassRole.TEACHER && role != ClassRole.ASSISTANT && role != ClassRole.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅本班老师或助教可管理");
        }
    }
}
