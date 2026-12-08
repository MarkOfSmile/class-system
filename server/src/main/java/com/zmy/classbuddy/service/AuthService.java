package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.AuthDtos;
import com.zmy.classbuddy.entity.UserEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.mapper.UserMapper;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.security.JwtTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final JwtTokenService jwtTokenService;
    private final WxLoginService wxLoginService;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;
    private final String defaultPassword;
    private final boolean allowDefaultPassword;

    public AuthService(UserMapper userMapper,
                       JwtTokenService jwtTokenService,
                       WxLoginService wxLoginService,
                       PasswordEncoder passwordEncoder,
                       Environment environment,
                       @Value("${class-buddy.auth.default-password:111111}") String defaultPassword,
                       @Value("${class-buddy.auth.allow-default-password:true}") boolean allowDefaultPassword) {
        this.userMapper = userMapper;
        this.jwtTokenService = jwtTokenService;
        this.wxLoginService = wxLoginService;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
        this.defaultPassword = defaultPassword;
        this.allowDefaultPassword = allowDefaultPassword;
    }

    /**
     * 账号密码登录。密码为空白的账号使用系统默认密码，首次登录成功后写入 BCrypt 散列。
     *
     * @param username 登录账号
     * @param password 明文密码
     */
    @Transactional
    public AuthDtos.LoginResponse passwordLogin(String username, String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "账号和密码不能为空");
        }
        UserEntity user = userMapper.selectByUsername(username.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "账号或密码错误"));
        if (!passwordMatches(user, password)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "账号或密码错误");
        }
        requireActive(user);
        upgradeToHashedPassword(user, password);
        return issue(user);
    }

    /** 真实调用微信 code2session，成功后按 openid 查找/创建用户。 */
    @Transactional
    public AuthDtos.LoginResponse wxLogin(String code) {
        String openid = wxLoginService.exchangeOpenid(code);
        UserEntity user = userMapper.selectByOpenid(openid)
                .orElseGet(() -> userMapper.save(newUser(openid, "微信用户", UserRole.STUDENT)));
        requireActive(user);
        return issue(user);
    }

    /** 仅 dev profile 可用；使用确定性 openid，避免重复 dev 登录触发唯一约束冲突。 */
    @Transactional
    public AuthDtos.LoginResponse devLogin(String displayName, String roleText) {
        if (!environment.acceptsProfiles(Profiles.of("dev"))) {
            throw new ApiException(HttpStatus.NOT_FOUND, "dev-login 仅在 dev profile 下可用");
        }
        UserRole role = parseRole(roleText);
        String openid = "dev:" + UUID.nameUUIDFromBytes((role.name() + ":" + displayName)
                .getBytes(StandardCharsets.UTF_8));
        UserEntity user = userMapper.selectByOpenid(openid)
                .orElseGet(() -> userMapper.save(newUser(openid, displayName, role)));
        requireActive(user);
        return issue(user);
    }

    public AuthDtos.UserResponse me(AuthUser current) {
        UserEntity user = userMapper.selectById(current.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "登录用户不存在或已被删除"));
        return AuthDtos.UserResponse.from(user);
    }

    private AuthDtos.LoginResponse issue(UserEntity user) {
        String token = jwtTokenService.issue(user.getId(), user.getRole(), user.getDisplayName());
        return new AuthDtos.LoginResponse(token, "Bearer",
                jwtTokenService.getExpirationSeconds(), AuthDtos.UserResponse.from(user));
    }

    private boolean passwordMatches(UserEntity user, String rawPassword) {
        String hash = user.getPasswordHash();
        if (!StringUtils.hasText(hash)) {
            // 演示/开发场景：未设置密码的账号统一用默认密码登录
            return allowDefaultPassword && defaultPassword.equals(rawPassword);
        }
        return passwordEncoder.matches(rawPassword, hash);
    }

    private void upgradeToHashedPassword(UserEntity user, String rawPassword) {
        if (!StringUtils.hasText(user.getPasswordHash())) {
            user.setPasswordHash(passwordEncoder.encode(rawPassword));
            userMapper.updateById(user);
        }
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
