package com.zmy.classbuddy.controller;

import com.zmy.classbuddy.common.ApiResponse;
import com.zmy.classbuddy.dto.HomeworkDtos;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.security.CurrentUser;
import com.zmy.classbuddy.service.HomeworkCommandService;
import com.zmy.classbuddy.service.HomeworkQueryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/homework")
public class HomeworkController {

    private final HomeworkQueryService homeworkQueryService;
    private final HomeworkCommandService homeworkCommandService;

    public HomeworkController(HomeworkQueryService homeworkQueryService,
                              HomeworkCommandService homeworkCommandService) {
        this.homeworkQueryService = homeworkQueryService;
        this.homeworkCommandService = homeworkCommandService;
    }

    @GetMapping
    public ApiResponse<List<HomeworkDtos.HomeworkResponse>> list(
            @CurrentUser AuthUser user,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(homeworkQueryService.list(user, classId, status));
    }

    @PostMapping
    public ApiResponse<HomeworkDtos.HomeworkResponse> create(
            @CurrentUser AuthUser user,
            @Valid @RequestBody HomeworkDtos.CreateHomeworkRequest request) {
        return ApiResponse.ok(homeworkCommandService.create(user, request));
    }

    @GetMapping("/{id}")
    public ApiResponse<HomeworkDtos.HomeworkResponse> get(@CurrentUser AuthUser user,
                                                          @PathVariable Long id) {
        return ApiResponse.ok(homeworkQueryService.get(user, id));
    }

    @PostMapping("/{id}/review")
    public ApiResponse<HomeworkDtos.HomeworkResponse> review(
            @CurrentUser AuthUser user,
            @PathVariable Long id,
            @Valid @RequestBody HomeworkDtos.ReviewHomeworkRequest request) {
        return ApiResponse.ok(homeworkCommandService.review(user, id, request));
    }

    @PostMapping("/{id}/submissions")
    public ApiResponse<HomeworkDtos.SubmissionResponse> submit(
            @CurrentUser AuthUser user,
            @PathVariable Long id,
            @Valid @RequestBody HomeworkDtos.SubmitHomeworkRequest request) {
        return ApiResponse.ok(homeworkCommandService.submit(user, id, request));
    }

    @PostMapping("/submissions/{id}/grade")
    public ApiResponse<HomeworkDtos.SubmissionResponse> grade(
            @CurrentUser AuthUser user,
            @PathVariable Long id,
            @Valid @RequestBody HomeworkDtos.GradeRequest request) {
        return ApiResponse.ok(homeworkCommandService.grade(user, id, request));
    }
}
