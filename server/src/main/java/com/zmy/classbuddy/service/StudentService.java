package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.JsonLists;
import com.zmy.classbuddy.dto.StudentDtos;
import com.zmy.classbuddy.entity.StudentEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.repository.StudentRepository;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository studentRepository;
    private final AccessControl accessControl;

    public StudentService(StudentRepository studentRepository, AccessControl accessControl) {
        this.studentRepository = studentRepository;
        this.accessControl = accessControl;
    }

    public StudentDtos.StudentResponse me(AuthUser user) {
        requireStudent(user);
        return StudentDtos.StudentResponse.from(findByUserId(user.id()));
    }

    @Transactional
    public StudentDtos.StudentResponse updateMe(AuthUser user, StudentDtos.UpdateStudentRequest request) {
        requireStudent(user);
        return update(findByUserId(user.id()), request);
    }

    public StudentDtos.StudentResponse get(AuthUser user, Long id) {
        StudentEntity student = findStudent(id);
        requireStaffAccess(user, student.getClassId());
        return StudentDtos.StudentResponse.from(student);
    }

    @Transactional
    public StudentDtos.StudentResponse update(AuthUser user, Long id, StudentDtos.UpdateStudentRequest request) {
        StudentEntity student = findStudent(id);
        requireStaffAccess(user, student.getClassId());
        return update(student, request);
    }

    private StudentDtos.StudentResponse update(StudentEntity student, StudentDtos.UpdateStudentRequest request) {
        student.setStudentNo(request.studentNo());
        student.setParentOpenids(JsonLists.toJson(normalizeParents(request.parentOpenids())));
        return StudentDtos.StudentResponse.from(studentRepository.save(student));
    }

    private List<String> normalizeParents(List<String> parents) {
        if (parents == null) {
            return List.of();
        }
        if (parents.size() > 10) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "家长 openid 最多 10 个");
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String parent : parents) {
            if (!StringUtils.hasText(parent) || parent.length() > 128) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "家长 openid 不能为空且长度不能超过 128");
            }
            unique.add(parent);
        }
        return List.copyOf(unique);
    }

    private void requireStudent(AuthUser user) {
        if (user.role() != UserRole.STUDENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅学生可访问个人档案");
        }
    }

    private void requireStaffAccess(AuthUser user, Long classId) {
        accessControl.requireClassAccess(user, classId);
        accessControl.requireStaff(user);
    }

    private StudentEntity findByUserId(Long userId) {
        return studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "学生档案不存在"));
    }

    private StudentEntity findStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "学生档案不存在"));
    }
}
