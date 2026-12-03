package com.zmy.classbuddy.controller;

import com.zmy.classbuddy.common.ApiResponse;
import com.zmy.classbuddy.dto.ClassDtos;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.security.CurrentUser;
import com.zmy.classbuddy.service.ClassService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/classes")
public class ClassController {

    private final ClassService classService;

    public ClassController(ClassService classService) {
        this.classService = classService;
    }

    @GetMapping
    public ApiResponse<List<ClassDtos.ClassResponse>> list(@CurrentUser AuthUser user) {
        return ApiResponse.ok(classService.list(user));
    }

    @PostMapping
    public ApiResponse<ClassDtos.ClassResponse> create(@CurrentUser AuthUser user,
                                                       @Valid @RequestBody ClassDtos.CreateClassRequest request) {
        return ApiResponse.ok(classService.create(user, request));
    }

    @GetMapping("/{id}/members")
    public ApiResponse<List<ClassDtos.ClassMemberResponse>> members(@CurrentUser AuthUser user,
                                                                    @PathVariable Long id) {
        return ApiResponse.ok(classService.members(user, id));
    }

    @PostMapping("/{id}/members")
    public ApiResponse<ClassDtos.ClassMemberResponse> addMember(@CurrentUser AuthUser user,
                                                                @PathVariable Long id,
                                                                @Valid @RequestBody ClassDtos.AddMemberRequest request) {
        return ApiResponse.ok(classService.addMember(user, id, request));
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ApiResponse<Void> removeMember(@CurrentUser AuthUser user,
                                          @PathVariable Long id,
                                          @PathVariable Long userId) {
        classService.removeMember(user, id, userId);
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}/members")
    public ApiResponse<Void> removeMemberByQuery(@CurrentUser AuthUser user,
                                                 @PathVariable Long id,
                                                 @RequestParam Long userId) {
        classService.removeMember(user, id, userId);
        return ApiResponse.ok();
    }
}
