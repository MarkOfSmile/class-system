package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.ClassDtos;
import com.zmy.classbuddy.entity.ClassEntity;
import com.zmy.classbuddy.entity.ClassMemberEntity;
import com.zmy.classbuddy.entity.ClassRole;
import com.zmy.classbuddy.entity.UserEntity;
import com.zmy.classbuddy.mapper.ClassMemberMapper;
import com.zmy.classbuddy.mapper.ClassMapper;
import com.zmy.classbuddy.mapper.StudentMapper;
import com.zmy.classbuddy.mapper.UserMapper;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ClassService {

    private final ClassMapper classMapper;
    private final ClassMemberMapper classMemberMapper;
    private final UserMapper userMapper;
    private final StudentMapper studentMapper;
    private final StudentDirectory studentDirectory;
    private final AccessControl accessControl;

    public ClassService(ClassMapper classMapper,
                        ClassMemberMapper classMemberMapper,
                        UserMapper userMapper,
                        StudentMapper studentMapper,
                        StudentDirectory studentDirectory,
                        AccessControl accessControl) {
        this.classMapper = classMapper;
        this.classMemberMapper = classMemberMapper;
        this.userMapper = userMapper;
        this.studentMapper = studentMapper;
        this.studentDirectory = studentDirectory;
        this.accessControl = accessControl;
    }

    public List<ClassDtos.ClassResponse> list(AuthUser user) {
        Set<Long> ids = accessControl.accessibleClassIds(user);
        if (ids.isEmpty()) {
            return List.of();
        }
        return classMapper.selectByIds(ids).stream()
                .map(ClassDtos.ClassResponse::from)
                .sorted(Comparator.comparing(ClassDtos.ClassResponse::id).reversed())
                .toList();
    }

    @Transactional
    public ClassDtos.ClassResponse create(AuthUser user, ClassDtos.CreateClassRequest request) {
        accessControl.requireAdmin(user);
        ClassEntity entity = new ClassEntity();
        entity.setName(request.name());
        entity.setSchoolName(request.schoolName());
        entity.setStatus(Status.ACTIVE);
        entity.setCreatedAt(LocalDateTime.now());
        ClassEntity saved = classMapper.save(entity);

        ClassMemberEntity membership = new ClassMemberEntity();
        membership.setClassId(saved.getId());
        membership.setUserId(user.id());
        membership.setRoleInClass(ClassRole.ADMIN.name());
        membership.setStatus(Status.ACTIVE);
        classMemberMapper.save(membership);

        return ClassDtos.ClassResponse.from(saved);
    }

    public List<ClassDtos.ClassMemberResponse> members(AuthUser user, Long classId) {
        accessControl.requireClassAccess(user, classId);
        List<ClassMemberEntity> members = classMemberMapper.findActiveByClass(classId, Status.ACTIVE);
        List<Long> userIds = members.stream().map(ClassMemberEntity::getUserId).toList();
        Map<Long, String> names = userIds.isEmpty() ? Map.of()
                : userMapper.selectByIds(userIds).stream()
                .collect(Collectors.toMap(UserEntity::getId, UserEntity::getDisplayName, (a, b) -> a));
        return members.stream()
                .map(member -> new ClassDtos.ClassMemberResponse(member.getId(), member.getClassId(),
                        member.getUserId(), names.getOrDefault(member.getUserId(), ""),
                        member.getRoleInClass(), member.getStatus()))
                .toList();
    }

    @Transactional
    public ClassDtos.ClassMemberResponse addMember(AuthUser user, Long classId,
                                                   ClassDtos.AddMemberRequest request) {
        accessControl.requireClassManager(user, classId);
        ClassRole classRole = parseClassRole(request.roleInClass());
        UserEntity target = userMapper.selectById(request.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "用户不存在"));
        classMemberMapper.findByClassAndUser(classId, target.getId()).ifPresent(existing -> {
            throw new ApiException(HttpStatus.CONFLICT, "该用户已是班级成员");
        });

        ClassMemberEntity membership = new ClassMemberEntity();
        membership.setClassId(classId);
        membership.setUserId(target.getId());
        membership.setRoleInClass(classRole.name());
        membership.setStatus(Status.ACTIVE);
        ClassMemberEntity saved = classMemberMapper.save(membership);

        if (classRole == ClassRole.STUDENT) {
            studentDirectory.requireOrCreate(target.getId(), classId);
        }
        return new ClassDtos.ClassMemberResponse(saved.getId(), saved.getClassId(), saved.getUserId(),
                target.getDisplayName(), saved.getRoleInClass(), saved.getStatus());
    }

    @Transactional
    public void removeMember(AuthUser user, Long classId, Long userId) {
        accessControl.requireClassManager(user, classId);
        long deleted = classMemberMapper.deleteByClassIdAndUserId(classId, userId);
        if (deleted == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "班级成员不存在");
        }
        studentMapper.findByUserId(userId).ifPresent(student -> {
            if (Objects.equals(student.getClassId(), classId)) {
                student.setStatus(Status.INACTIVE);
                studentMapper.save(student);
            }
        });
    }

    private ClassRole parseClassRole(String value) {
        try {
            return ClassRole.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "roleInClass 必须是 ADMIN / TEACHER / ASSISTANT / STUDENT 之一： " + value);
        }
    }
}
