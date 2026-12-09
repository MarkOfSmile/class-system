package com.zmy.classbuddy.controller;

import com.zmy.classbuddy.common.ApiResponse;
import com.zmy.classbuddy.dto.IssueDtos;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.security.CurrentUser;
import com.zmy.classbuddy.service.PronunciationIssueService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/checkin/records")
public class IssueController {

    private final PronunciationIssueService issueService;

    public IssueController(PronunciationIssueService issueService) {
        this.issueService = issueService;
    }

    @GetMapping("/{recordId}/issues")
    public ApiResponse<List<IssueDtos.IssueResponse>> list(@CurrentUser AuthUser user,
                                                           @PathVariable Long recordId) {
        return ApiResponse.ok(issueService.listByRecord(user, recordId));
    }

    @PostMapping("/{recordId}/issues")
    public ApiResponse<IssueDtos.IssueResponse> add(
            @CurrentUser AuthUser user,
            @PathVariable Long recordId,
            @Valid @RequestBody IssueDtos.CreateIssueRequest request) {
        return ApiResponse.ok(issueService.addIssue(user, recordId, request));
    }

    /** 更新录音转写：一期人工录入，二期 ASR 回填复用。 */
    @PatchMapping("/{recordId}/transcript")
    public ApiResponse<Void> transcript(
            @CurrentUser AuthUser user,
            @PathVariable Long recordId,
            @Valid @RequestBody IssueDtos.UpdateTranscriptRequest request) {
        issueService.updateTranscript(user, recordId, request);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/issues/{issueId}")
    public ApiResponse<Void> delete(@CurrentUser AuthUser user, @PathVariable Long issueId) {
        issueService.deleteIssue(user, issueId);
        return ApiResponse.ok(null);
    }
}
