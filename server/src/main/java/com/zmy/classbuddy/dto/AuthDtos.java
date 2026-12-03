package com.zmy.classbuddy.dto;

import com.zmy.classbuddy.entity.UserEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record WxLoginRequest(@NotBlank(message = "code 不能为空") String code) {
    }

    public record DevLoginRequest(
            @NotBlank(message = "displayName 不能为空") @Size(max = 64) String displayName,
            @NotBlank(message = "role 不能为空") String role) {
    }

    public record UserResponse(Long id, String openid, String phone, String displayName,
                               String role, String status, LocalDateTime createdAt) {
        public static UserResponse from(UserEntity user) {
            return new UserResponse(user.getId(), user.getOpenid(), user.getPhone(),
                    user.getDisplayName(), user.getRole() == null ? null : user.getRole().name(),
                    user.getStatus(), user.getCreatedAt());
        }
    }

    public record LoginResponse(String token, String tokenType, long expiresInSeconds, UserResponse user) {
    }
}
