package com.zmy.classbuddy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.entity.UserEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.repository.CheckinRecordRepository;
import com.zmy.classbuddy.repository.CheckinTaskRepository;
import com.zmy.classbuddy.repository.ClassMemberRepository;
import com.zmy.classbuddy.repository.ClassRepository;
import com.zmy.classbuddy.repository.HomeworkRepository;
import com.zmy.classbuddy.repository.HomeworkSubmissionRepository;
import com.zmy.classbuddy.repository.NotificationRepository;
import com.zmy.classbuddy.repository.PronunciationCorrectionRepository;
import com.zmy.classbuddy.repository.StudentRepository;
import com.zmy.classbuddy.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 上下文加载 + HTTP 冒烟测试：排除需要真实数据库的自动配置，Repository 以 MockitoBean 注入，
 * 在无需 MySQL 的情况下验证 Bean 装配、Security、统一响应与 JWT 全链路。
 */
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration",
        "spring.flyway.enabled=false"
})
@AutoConfigureMockMvc
class ClassBuddyApplicationTests {

    @MockitoBean
    private UserRepository userRepository;
    @MockitoBean
    private ClassRepository classRepository;
    @MockitoBean
    private ClassMemberRepository classMemberRepository;
    @MockitoBean
    private StudentRepository studentRepository;
    @MockitoBean
    private HomeworkRepository homeworkRepository;
    @MockitoBean
    private HomeworkSubmissionRepository homeworkSubmissionRepository;
    @MockitoBean
    private CheckinTaskRepository checkinTaskRepository;
    @MockitoBean
    private CheckinRecordRepository checkinRecordRepository;
    @MockitoBean
    private PronunciationCorrectionRepository pronunciationCorrectionRepository;
    @MockitoBean
    private NotificationRepository notificationRepository;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void stubUserRepository() {
        when(userRepository.findByOpenid(anyString())).thenReturn(Optional.empty());
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> {
            UserEntity entity = invocation.getArgument(0);
            entity.setId(1L);
            return entity;
        });
        UserEntity persisted = new UserEntity();
        persisted.setId(1L);
        persisted.setOpenid("dev:mock");
        persisted.setDisplayName("Admin Dev");
        persisted.setRole(UserRole.ADMIN);
        persisted.setStatus(Status.ACTIVE);
        persisted.setCreatedAt(LocalDateTime.now());
        when(userRepository.findById(1L)).thenReturn(Optional.of(persisted));
    }

    @Test
    void contextLoads() {
        // Bean 装配成功即通过
    }

    @Test
    void wxLoginReturnsExplicit503WhenNotConfigured() throws Exception {
        mockMvc.perform(post("/api/auth/wx-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"fake-code\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value(503))
                .andExpect(jsonPath("$.message", containsString("微信登录未配置")));
    }

    @Test
    void protectedEndpointRequiresJwt() throws Exception {
        mockMvc.perform(get("/api/classes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void devLoginIssuesJwtAndMeWorks() throws Exception {
        String body = mockMvc.perform(post("/api/auth/dev-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Admin Dev\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.user.role").value("ADMIN"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        JsonNode root = objectMapper.readTree(body);
        String token = root.path("data").path("token").asText();
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.role").value("ADMIN"));
    }
}
