package com.zmy.classbuddy.controller;

import com.zmy.classbuddy.common.ApiResponse;
import com.zmy.classbuddy.dto.TextbookDtos;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.security.CurrentUser;
import com.zmy.classbuddy.service.TextbookService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/textbooks")
public class TextbookController {

    private final TextbookService textbookService;

    public TextbookController(TextbookService textbookService) {
        this.textbookService = textbookService;
    }

    @GetMapping
    public ApiResponse<List<TextbookDtos.TextbookResponse>> list() {
        return ApiResponse.ok(textbookService.listTextbooks());
    }

    @GetMapping("/{id}")
    public ApiResponse<TextbookDtos.TextbookResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(textbookService.requireTextbook(id));
    }

    @PostMapping
    public ApiResponse<TextbookDtos.TextbookResponse> create(
            @CurrentUser AuthUser user,
            @Valid @RequestBody TextbookDtos.CreateTextbookRequest request) {
        return ApiResponse.ok(textbookService.createTextbook(user, request));
    }

    @PostMapping("/{id}/units")
    public ApiResponse<TextbookDtos.TextbookResponse> createUnit(
            @CurrentUser AuthUser user,
            @PathVariable Long id,
            @Valid @RequestBody TextbookDtos.CreateUnitRequest request) {
        // 路径 ID 优先，防止 body 与路径不一致
        TextbookDtos.CreateUnitRequest normalized = new TextbookDtos.CreateUnitRequest(
                id, request.title(), request.pageFrom(), request.pageTo(), request.sortNo());
        return ApiResponse.ok(textbookService.createUnit(user, normalized));
    }

    @PostMapping("/units/{unitId}/audio")
    public ApiResponse<TextbookDtos.TextbookResponse> createAudio(
            @CurrentUser AuthUser user,
            @PathVariable Long unitId,
            @Valid @RequestBody TextbookDtos.CreateAudioRequest request) {
        TextbookDtos.CreateAudioRequest normalized = new TextbookDtos.CreateAudioRequest(
                unitId, request.title(), request.audioUrl(), request.skill(),
                request.pageRef(), request.transcript(), request.durationSec(), request.sortNo());
        return ApiResponse.ok(textbookService.createAudio(user, normalized));
    }

    @DeleteMapping("/audio/{audioId}")
    public ApiResponse<Void> archiveAudio(@CurrentUser AuthUser user, @PathVariable Long audioId) {
        textbookService.archiveAudio(user, audioId);
        return ApiResponse.ok(null);
    }
}
