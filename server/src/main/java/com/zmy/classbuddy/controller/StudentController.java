package com.zmy.classbuddy.controller;

import com.zmy.classbuddy.common.ApiResponse;
import com.zmy.classbuddy.dto.StudentDtos;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.security.CurrentUser;
import com.zmy.classbuddy.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/me")
    public ApiResponse<StudentDtos.StudentResponse> me(@CurrentUser AuthUser user) {
        return ApiResponse.ok(studentService.me(user));
    }

    @PutMapping("/me")
    public ApiResponse<StudentDtos.StudentResponse> updateMe(
            @CurrentUser AuthUser user,
            @Valid @RequestBody StudentDtos.UpdateStudentRequest request) {
        return ApiResponse.ok(studentService.updateMe(user, request));
    }

    @GetMapping("/{id}")
    public ApiResponse<StudentDtos.StudentResponse> get(@CurrentUser AuthUser user, @PathVariable Long id) {
        return ApiResponse.ok(studentService.get(user, id));
    }

    @PutMapping("/{id}")
    public ApiResponse<StudentDtos.StudentResponse> update(
            @CurrentUser AuthUser user,
            @PathVariable Long id,
            @Valid @RequestBody StudentDtos.UpdateStudentRequest request) {
        return ApiResponse.ok(studentService.update(user, id, request));
    }
}
