package com.zmy.classbuddy.controller;

import com.zmy.classbuddy.common.ApiResponse;
import com.zmy.classbuddy.dto.ReportDtos;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.security.CurrentUser;
import com.zmy.classbuddy.service.WeeklyReportService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final WeeklyReportService reportService;

    public ReportController(WeeklyReportService reportService) {
        this.reportService = reportService;
    }

    /** 周报列表：同一周一条，DRAFT 初稿/FINAL 终稿。 */
    @GetMapping
    public ApiResponse<List<ReportDtos.ReportResponse>> list(@CurrentUser AuthUser user,
                                                             @RequestParam Long classId) {
        return ApiResponse.ok(reportService.list(user, classId));
    }

    /** 按周查询（前端常用）：weekStart 为周一，缺省取本周。 */
    @GetMapping("/week")
    public ApiResponse<ReportDtos.ReportResponse> byWeek(
            @CurrentUser AuthUser user,
            @RequestParam Long classId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        return ApiResponse.ok(reportService.getByWeek(user, classId, weekStart));
    }

    @GetMapping("/{id}")
    public ApiResponse<ReportDtos.ReportResponse> get(@CurrentUser AuthUser user,
                                                      @PathVariable Long id) {
        return ApiResponse.ok(reportService.get(user, id));
    }

    /** 生成/重建初稿；refresh=true 时按当天补齐（周五补周五数据），不覆盖手工改判。 */
    @PostMapping("/generate")
    public ApiResponse<ReportDtos.ReportResponse> generate(
            @CurrentUser AuthUser user,
            @RequestParam Long classId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
            @RequestParam(defaultValue = "false") boolean refresh,
            @RequestBody(required = false) ReportDtos.GenerateRequest request) {
        return ApiResponse.ok(reportService.generate(user, classId, weekStart,
                request == null ? null : request.title(), refresh));
    }

    /** 老师改判格子。 */
    @PatchMapping("/{id}/items/{itemId}")
    public ApiResponse<ReportDtos.ReportResponse> updateItem(
            @CurrentUser AuthUser user,
            @PathVariable Long id,
            @PathVariable Long itemId,
            @Valid @RequestBody ReportDtos.ItemUpdateRequest request) {
        return ApiResponse.ok(reportService.updateItem(user, id, itemId, request));
    }

    /** 周五定稿：锁定。 */
    @PostMapping("/{id}/finalize")
    public ApiResponse<ReportDtos.ReportResponse> finalize(
            @CurrentUser AuthUser user,
            @PathVariable Long id,
            @RequestBody(required = false) ReportDtos.FinalizeRequest request) {
        return ApiResponse.ok(reportService.finalize(user, id, request));
    }

    /** 重新打开终稿（留痕）。 */
    @PostMapping("/{id}/reopen")
    public ApiResponse<ReportDtos.ReportResponse> reopen(@CurrentUser AuthUser user,
                                                         @PathVariable Long id) {
        return ApiResponse.ok(reportService.reopen(user, id));
    }
}
