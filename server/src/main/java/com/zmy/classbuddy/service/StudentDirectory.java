package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.entity.StudentEntity;
import com.zmy.classbuddy.repository.StudentRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

/** 学生档案统一入口：提交作业/打卡时保证存在 students 记录。 */
@Service
public class StudentDirectory {

    private final StudentRepository studentRepository;

    public StudentDirectory(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public Optional<Long> findStudentId(Long userId) {
        return studentRepository.findByUserId(userId).map(StudentEntity::getId);
    }

    public StudentEntity requireOrCreate(Long userId, Long classId) {
        return studentRepository.findByUserId(userId)
                .map(existing -> {
                    existing.setClassId(classId);
                    existing.setStatus(Status.ACTIVE);
                    return studentRepository.save(existing);
                })
                .orElseGet(() -> {
                    StudentEntity student = new StudentEntity();
                    student.setUserId(userId);
                    student.setClassId(classId);
                    student.setParentOpenids("[]");
                    student.setStatus(Status.ACTIVE);
                    return studentRepository.save(student);
                });
    }
}
