package com.zmy.classbuddy;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.AuthDtos;
import com.zmy.classbuddy.entity.UserEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.mapper.UserMapper;
import com.zmy.classbuddy.security.JwtTokenService;
import com.zmy.classbuddy.service.AuthService;
import com.zmy.classbuddy.service.WxLoginService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 账号密码登录：默认管理员、默认密码兜底与错误密码拒绝。 */
class AuthPasswordLoginTest {

    private static final String DEFAULT_PASSWORD = "111111";

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private UserMapper userMapper;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        JwtTokenService jwtTokenService = mock(JwtTokenService.class);
        when(jwtTokenService.issue(any(), any(), anyString())).thenReturn("jwt-token");
        when(jwtTokenService.getExpirationSeconds()).thenReturn(604800L);

        authService = new AuthService(userMapper, jwtTokenService, mock(WxLoginService.class),
                passwordEncoder, mock(Environment.class), DEFAULT_PASSWORD, true);
    }

    @Test
    void adminLoginWithSeededPasswordSucceeds() {
        UserEntity admin = user(1L, "admin", passwordEncoder.encode("admin"), UserRole.ADMIN);
        when(userMapper.selectByUsername("admin")).thenReturn(Optional.of(admin));

        AuthDtos.LoginResponse response = authService.passwordLogin("admin", "admin");

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.user().username()).isEqualTo("admin");
        assertThat(response.user().role()).isEqualTo("ADMIN");
        // 已设置散列的账号不重复写库
        verify(userMapper, never()).updateById(any());
    }

    @Test
    void wrongPasswordIsRejected() {
        UserEntity admin = user(1L, "admin", passwordEncoder.encode("admin"), UserRole.ADMIN);
        when(userMapper.selectByUsername("admin")).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> authService.passwordLogin("admin", "wrong"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("账号或密码错误");
    }

    @Test
    void unknownAccountIsRejected() {
        when(userMapper.selectByUsername("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.passwordLogin("nobody", DEFAULT_PASSWORD))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("账号或密码错误");
    }

    @Test
    void accountWithoutHashFallsBackToDefaultPasswordAndUpgradesToHash() {
        UserEntity teacher = user(2L, "teacher", null, UserRole.TEACHER);
        when(userMapper.selectByUsername("teacher")).thenReturn(Optional.of(teacher));

        AuthDtos.LoginResponse response = authService.passwordLogin("teacher", DEFAULT_PASSWORD);

        assertThat(response.user().role()).isEqualTo("TEACHER");
        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userMapper).updateById(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isNotBlank().isNotEqualTo(DEFAULT_PASSWORD);
        assertThat(passwordEncoder.matches(DEFAULT_PASSWORD, captor.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void disabledAccountCannotLogin() {
        UserEntity blocked = user(3L, "blocked", passwordEncoder.encode(DEFAULT_PASSWORD), UserRole.STUDENT);
        blocked.setStatus(Status.INACTIVE);
        when(userMapper.selectByUsername("blocked")).thenReturn(Optional.of(blocked));

        assertThatThrownBy(() -> authService.passwordLogin("blocked", DEFAULT_PASSWORD))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("账号已被停用");
    }

    private UserEntity user(Long id, String username, String passwordHash, UserRole role) {
        UserEntity user = new UserEntity();
        user.setId(id);
        user.setUsername(username);
        user.setPasswordHash(passwordHash);
        user.setDisplayName(username);
        user.setRole(role);
        user.setStatus(Status.ACTIVE);
        return user;
    }
}
