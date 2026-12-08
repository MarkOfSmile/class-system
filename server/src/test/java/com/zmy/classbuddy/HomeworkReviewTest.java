package com.zmy.classbuddy;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.HomeworkDtos;
import com.zmy.classbuddy.entity.HomeworkEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.repository.HomeworkRepository;
import com.zmy.classbuddy.repository.HomeworkSubmissionRepository;
import com.zmy.classbuddy.repository.StudentRepository;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.service.HomeworkCommandService;
import com.zmy.classbuddy.service.HomeworkQueryService;
import com.zmy.classbuddy.service.NotificationService;
import com.zmy.classbuddy.service.StudentDirectory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HomeworkReviewTest {

    @Mock
    private HomeworkRepository homeworkRepository;
    @Mock
    private HomeworkSubmissionRepository submissionRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private StudentDirectory studentDirectory;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AccessControl accessControl;
    private HomeworkQueryService queryService;
    private HomeworkCommandService service;

    @BeforeEach
    void setUp() {
        queryService = new HomeworkQueryService(homeworkRepository, accessControl);
        service = new HomeworkCommandService(queryService, homeworkRepository, submissionRepository,
                studentRepository, studentDirectory, notificationService, accessControl);
    }

    @Test
    void teacherApprovesPendingHomework() {
        stubHomework(Status.PENDING_APPROVAL);
        when(homeworkRepository.save(any(HomeworkEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        AuthUser teacher = new AuthUser(2L, UserRole.TEACHER, "老师");
        HomeworkDtos.HomeworkResponse result = service.review(teacher, 1L,
                new HomeworkDtos.ReviewHomeworkRequest(true, "通过"));
        assertEquals(Status.PUBLISHED, result.status());
        assertEquals(2L, result.reviewedBy());
        assertEquals("通过", result.reviewComment());
        verify(notificationService, never()).notify(anyLong(), any(), any(), any());
    }

    @Test
    void assistantCannotApprove() {
        ApiException error = assertThrows(ApiException.class, () -> service.review(
                new AuthUser(2L, UserRole.ASSISTANT, "助教"), 1L,
                new HomeworkDtos.ReviewHomeworkRequest(true, null)));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verify(accessControl, never()).requireClassAccess(any(), anyLong());
    }

    @Test
    void studentCannotApprove() {
        ApiException error = assertThrows(ApiException.class, () -> service.review(
                new AuthUser(3L, UserRole.STUDENT, "学生"), 1L,
                new HomeworkDtos.ReviewHomeworkRequest(false, null)));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
    }

    @Test
    void nonMemberCannotApprove() {
        when(homeworkRepository.findById(1L)).thenReturn(Optional.of(homework(Status.PENDING_APPROVAL)));
        doThrow(new ApiException(HttpStatus.FORBIDDEN, "无权访问"))
                .when(accessControl).requireClassAccess(any(), anyLong());
        ApiException error = assertThrows(ApiException.class, () -> service.review(
                new AuthUser(2L, UserRole.TEACHER, "老师"), 1L,
                new HomeworkDtos.ReviewHomeworkRequest(true, null)));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
    }

    @Test
    void publishedHomeworkCannotBeReviewedAgain() {
        when(homeworkRepository.findById(1L)).thenReturn(Optional.of(homework(Status.PUBLISHED)));
        ApiException error = assertThrows(ApiException.class, () -> service.review(
                new AuthUser(2L, UserRole.TEACHER, "老师"), 1L,
                new HomeworkDtos.ReviewHomeworkRequest(true, null)));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(notificationService, never()).notify(anyLong(), any(), any(), any());
    }

    @Test
    void rejectedHomeworkNotifiesCreator() {
        stubHomework(Status.PENDING_APPROVAL);
        when(homeworkRepository.save(any(HomeworkEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        HomeworkDtos.HomeworkResponse result = service.review(new AuthUser(2L, UserRole.ADMIN, "管理员"),
                1L, new HomeworkDtos.ReviewHomeworkRequest(false, "内容需完善"));
        assertEquals(Status.REJECTED, result.status());
        verify(notificationService).notify(9L, Status.HOMEWORK,
                "作业未通过审批：作业", "内容需完善");
    }

    private void stubHomework(String status) {
        when(homeworkRepository.findById(1L)).thenReturn(Optional.of(homework(status)));
    }

    private HomeworkEntity homework(String status) {
        HomeworkEntity entity = new HomeworkEntity();
        entity.setId(1L);
        entity.setClassId(5L);
        entity.setCreatorId(9L);
        entity.setTitle("作业");
        entity.setStatus(status);
        return entity;
    }
}
