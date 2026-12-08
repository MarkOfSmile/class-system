package com.zmy.classbuddy.controller;

import com.zmy.classbuddy.common.ApiResponse;
import com.zmy.classbuddy.dto.AuthDtos;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.security.CurrentUser;
import com.zmy.classbuddy.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/password-login")
    public ApiResponse<AuthDtos.LoginResponse> passwordLogin(
            @Valid @RequestBody AuthDtos.PasswordLoginRequest request) {
        return ApiResponse.ok(authService.passwordLogin(request.username(), request.password()));
    }

    @PostMapping("/wx-login")
    public ApiResponse<AuthDtos.LoginResponse> wxLogin(@Valid @RequestBody AuthDtos.WxLoginRequest request) {
        return ApiResponse.ok(authService.wxLogin(request.code()));
    }

    @GetMapping("/me")
    public ApiResponse<AuthDtos.UserResponse> me(@CurrentUser AuthUser current) {
        return ApiResponse.ok(authService.me(current));
    }
}
