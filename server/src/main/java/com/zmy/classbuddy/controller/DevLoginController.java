package com.zmy.classbuddy.controller;

import com.zmy.classbuddy.common.ApiResponse;
import com.zmy.classbuddy.dto.AuthDtos;
import com.zmy.classbuddy.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 开发用登录：仅 dev profile + class-buddy.dev-login-enabled=true 时注册该端点。 */
@RestController
@Profile("dev")
@ConditionalOnProperty(name = "class-buddy.dev-login-enabled", havingValue = "true")
public class DevLoginController {

    private final AuthService authService;

    public DevLoginController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/api/auth/dev-login")
    public ApiResponse<AuthDtos.LoginResponse> devLogin(@Valid @RequestBody AuthDtos.DevLoginRequest request) {
        return ApiResponse.ok(authService.devLogin(request.displayName(), request.role()));
    }
}
