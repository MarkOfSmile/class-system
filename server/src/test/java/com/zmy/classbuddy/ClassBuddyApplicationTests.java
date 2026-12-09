package com.zmy.classbuddy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.entity.UserEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.mapper.CheckinRecordMapper;
import com.zmy.classbuddy.mapper.CheckinTaskMapper;
import com.zmy.classbuddy.mapper.ClassMemberMapper;
import com.zmy.classbuddy.mapper.ClassMapper;
import com.zmy.classbuddy.mapper.HomeworkMapper;
import com.zmy.classbuddy.mapper.HomeworkSubmissionMapper;
import com.zmy.classbuddy.mapper.NotificationMapper;
import com.zmy.classbuddy.mapper.PronunciationCorrectionMapper;
import com.zmy.classbuddy.mapper.PronunciationIssueMapper;
import com.zmy.classbuddy.mapper.StudentMapper;
import com.zmy.classbuddy.mapper.TextbookAudioMapper;
import com.zmy.classbuddy.mapper.TextbookMapper;
import com.zmy.classbuddy.mapper.TextbookUnitMapper;
import com.zmy.classbuddy.mapper.UserMapper;
import com.zmy.classbuddy.mapper.WeeklyReportItemMapper;
import com.zmy.classbuddy.mapper.WeeklyReportMapper;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 上下文加载 + HTTP 冒烟测试：排除需要真实数据库的自动配置，Mapper 以 MockitoBean 注入，
 * 在无需 MySQL 的情况下验证 Bean 装配、Security、统一响应与 JWT 全链路。
 */
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                + "org.mybatis.spring.boot.autoconfigure.MybatisAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration",
        "spring.flyway.enabled=false",
        "class-buddy.seed-demo-data=false",
        "class-buddy.report-scheduler.enabled=false",
        "app.storage.local-path=target/test-uploads"
})
@AutoConfigureMockMvc
class ClassBuddyApplicationTests {

    @MockitoBean
    private UserMapper userMapper;
    @MockitoBean
    private ClassMapper classMapper;
    @MockitoBean
    private ClassMemberMapper classMemberMapper;
    @MockitoBean
    private StudentMapper studentMapper;
    @MockitoBean
    private HomeworkMapper homeworkMapper;
    @MockitoBean
    private HomeworkSubmissionMapper homeworkSubmissionMapper;
    @MockitoBean
    private CheckinTaskMapper checkinTaskMapper;
    @MockitoBean
    private CheckinRecordMapper checkinRecordMapper;
    @MockitoBean
    private PronunciationCorrectionMapper pronunciationCorrectionMapper;
    @MockitoBean
    private NotificationMapper notificationMapper;
    @MockitoBean
    private TextbookMapper textbookMapper;
    @MockitoBean
    private TextbookUnitMapper textbookUnitMapper;
    @MockitoBean
    private TextbookAudioMapper textbookAudioMapper;
    @MockitoBean
    private PronunciationIssueMapper pronunciationIssueMapper;
    @MockitoBean
    private WeeklyReportMapper weeklyReportMapper;
    @MockitoBean
    private WeeklyReportItemMapper weeklyReportItemMapper;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void stubUserMapper() {
        when(userMapper.selectByOpenid(anyString())).thenReturn(Optional.empty());
        when(userMapper.save(any(UserEntity.class))).thenAnswer(invocation -> {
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
        when(userMapper.selectById(1L)).thenReturn(Optional.of(persisted));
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

    @Test
    void reviewRejectsMissingApprove() throws Exception {
        mockMvc.perform(post("/api/homework/1/review")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\"缺少审批结果\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void studentUpdateRejectsTooLongStudentNo() throws Exception {
        mockMvc.perform(put("/api/students/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentNo\":\"" + "x".repeat(33) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void readAllRouteUsesBulkUpdate() throws Exception {
        when(notificationMapper.markAllRead(1L)).thenReturn(2);
        mockMvc.perform(post("/api/notifications/read-all")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updatedCount").value(2));
    }

    @Test
    void fileReadRejectsPathTraversal() throws Exception {
        mockMvc.perform(get("/api/files/..%2Fapplication.yml")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken()))
                .andExpect(status().isBadRequest());
    }

    private String adminToken() throws Exception {
        String body = mockMvc.perform(post("/api/auth/dev-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Admin Dev\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(body).path("data").path("token").asText();
    }
}
