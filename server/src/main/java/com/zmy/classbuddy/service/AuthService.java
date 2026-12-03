package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.AuthDtos;
import com.zmy.classbuddy.entity.UserEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.repository.UserRepository;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.security.JwtTokenService;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final JwtTokenService jwtTokenService;
    private final WxLoginService wxLoginService;
    private final Environment environment;

    public AuthService(UserRepository userRepository,
                       JwtTokenService jwtTokenService,
                       WxLoginService wxLoginService,
                       Environment environment) {
        this.userRepository = userRepository;
        this.jwtTokenService = jwtTokenService;
        this.wxLoginService = wxLoginService;
        this.environment = environment;
    }

    /** 真实调用微信 code2session，成功后按 openid 查找/创建用户。 */
    public AuthDtos.LoginResponse wxLogin(String code) {
        String openid = wxLoginService.exchangeOpenid(code);
        UserEntity user = userRepository.findByOpenid(openid)
                .orElseGet(() -> userRepository.save(newUser(openid, "微信用户", UserRole.STUDENT)));
        requireActive(user);
        return issue(user);
    }

    /** 仅 dev profile 可用；使用确定性 openid，避免重复 dev 登录触发唯一约束冲突。 */
    public AuthDtos.LoginResponse devLogin(String displayName, String roleText) {
        if (!environment.acceptsProfiles(Profiles.of("dev"))) {
            throw new ApiException(HttpStatus.NOT_FOUND, "dev-login 仅在 dev profile 下可用");
        }
        UserRole role = parseRole(roleText);
        String openid = "dev:" + UUID.nameUUIDFromBytes((role.name() + ":" + displayName)
                .getBytes(StandardCharsets.UTF_8));
        UserEntity user = userRepository.findByOpenid(openid)
                .orElseGet(() -> userRepository.save(newUser(openid, displayName, role)));
        requireActive(user);
        return issue(user);
    }

    public AuthDtos.UserResponse me(AuthUser current) {
        UserEntity user = userRepository.findById(current.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "登录用户不存在或已被删除"));
        return AuthDtos.UserResponse.from(user);
    }

    private AuthDtos.LoginResponse issue(UserEntity user) {
        String token = jwtTokenService.issue(user.getId(), user.getRole(), user.getDisplayName());
        return new AuthDtos.LoginResponse(token, "Bearer",
                jwtTokenService.getExpirationSeconds(), AuthDtos.UserResponse.from(user));
    }

    private UserEntity newUser(String openid, String displayName, UserRole role) {
        UserEntity user = new UserEntity();
        user.setOpenid(openid);
        user.setDisplayName(displayName);
        user.setRole(role);
        user.setStatus(Status.ACTIVE);
        user.setCreatedAt(LocalDateTime.now());
        return user;
    }

    private void requireActive(UserEntity user) {
        if (!Status.ACTIVE.equals(user.getStatus())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "账号已被停用");
        }
    }

    private UserRole parseRole(String roleText) {
        try {
            return UserRole.valueOf(roleText.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "role 必须是 ADMIN / TEACHER / ASSISTANT / STUDENT 之一： " + roleText);
        }
    }
}
