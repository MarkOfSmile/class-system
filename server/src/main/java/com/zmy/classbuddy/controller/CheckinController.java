package com.zmy.classbuddy.controller;

import com.zmy.classbuddy.common.ApiResponse;
import com.zmy.classbuddy.dto.CheckinDtos;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.security.CurrentUser;
import com.zmy.classbuddy.service.CheckinCommandService;
import com.zmy.classbuddy.service.CheckinQueryService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/checkin")
public class CheckinController {

    private final CheckinQueryService checkinQueryService;
    private final CheckinCommandService checkinCommandService;

    public CheckinController(CheckinQueryService checkinQueryService,
                             CheckinCommandService checkinCommandService) {
        this.checkinQueryService = checkinQueryService;
        this.checkinCommandService = checkinCommandService;
    }

    @GetMapping("/tasks")
    public ApiResponse<List<CheckinDtos.TaskResponse>> tasks(
            @CurrentUser AuthUser user,
            @RequestParam(required = false) Long classId) {
        return ApiResponse.ok(checkinQueryService.listTasks(user, classId));
    }

    @PostMapping("/tasks")
    public ApiResponse<CheckinDtos.TaskResponse> createTask(
            @CurrentUser AuthUser user,
            @Valid @RequestBody CheckinDtos.CreateTaskRequest request) {
        return ApiResponse.ok(checkinCommandService.createTask(user, request));
    }

    @GetMapping("/tasks/{id}/records")
    public ApiResponse<List<CheckinDtos.RecordResponse>> records(
            @CurrentUser AuthUser user,
            @PathVariable Long id,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ApiResponse.ok(checkinQueryService.listRecords(user, id, date));
    }

    @PostMapping("/records")
    public ApiResponse<CheckinDtos.RecordResponse> createRecord(
            @CurrentUser AuthUser user,
            @Valid @RequestBody CheckinDtos.CreateRecordRequest request) {
        return ApiResponse.ok(checkinCommandService.createRecord(user, request));
    }

    @PostMapping("/records/{id}/corrections")
    public ApiResponse<CheckinDtos.CorrectionResponse> addCorrection(
            @CurrentUser AuthUser user,
            @PathVariable Long id,
            @Valid @RequestBody CheckinDtos.CreateCorrectionRequest request) {
        return ApiResponse.ok(checkinCommandService.addCorrection(user, id, request));
    }

    @GetMapping("/records/{id}/chain")
    public ApiResponse<CheckinDtos.ChainResponse> chain(@CurrentUser AuthUser user,
                                                        @PathVariable Long id) {
        return ApiResponse.ok(checkinQueryService.chain(user, id));
    }

    @GetMapping("/weekly")
    public ApiResponse<CheckinDtos.WeeklyResponse> weekly(
            @CurrentUser AuthUser user,
            @RequestParam Long classId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        return ApiResponse.ok(checkinQueryService.weekly(user, classId, weekStart));
    }
}
