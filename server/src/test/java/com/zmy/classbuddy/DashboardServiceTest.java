package com.zmy.classbuddy;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.DashboardDtos;
import com.zmy.classbuddy.entity.StudentEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.repository.CheckinRecordRepository;
import com.zmy.classbuddy.repository.CheckinTaskRepository;
import com.zmy.classbuddy.repository.HomeworkRepository;
import com.zmy.classbuddy.repository.HomeworkSubmissionRepository;
import com.zmy.classbuddy.repository.StudentRepository;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.service.DashboardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private AccessControl accessControl;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private HomeworkRepository homeworkRepository;
    @Mock
    private HomeworkSubmissionRepository submissionRepository;
    @Mock
    private CheckinTaskRepository taskRepository;
    @Mock
    private CheckinRecordRepository recordRepository;
    private DashboardService service;

    @BeforeEach
    void setUp() {
        service = new DashboardService(accessControl, studentRepository, homeworkRepository,
                submissionRepository, taskRepository, recordRepository);
    }

    private com.zmy.classbuddy.entity.HomeworkEntity homework(Long id) {
        com.zmy.classbuddy.entity.HomeworkEntity entity = new com.zmy.classbuddy.entity.HomeworkEntity();
        entity.setId(id);
        return entity;
    }

    @Test
    void staffAggregatesAccessibleClasses() {
        AuthUser admin = new AuthUser(1L, UserRole.ADMIN, "管理员");
        when(accessControl.accessibleClassIds(admin)).thenReturn(Set.of(1L, 2L));
        when(studentRepository.countByClassIdAndStatus(1L, Status.ACTIVE)).thenReturn(10L);
        when(studentRepository.countByClassIdAndStatus(2L, Status.ACTIVE)).thenReturn(20L);
        when(homeworkRepository.countByClassIdInAndStatus(Set.of(1L, 2L), Status.PUBLISHED)).thenReturn(5L);
        when(homeworkRepository.findByClassIdsAndStatus(Set.of(1L, 2L), Status.PUBLISHED))
                .thenReturn(List.of(homework(1L), homework(2L), homework(3L)));
        when(submissionRepository.countByHomeworkIdsAndStatus(anyCollection(), eq(Status.SUBMITTED))).thenReturn(2L);
        com.zmy.classbuddy.entity.CheckinTaskEntity task = new com.zmy.classbuddy.entity.CheckinTaskEntity();
        task.setId(20L);
        when(taskRepository.findActiveByClassIds(Set.of(1L, 2L), Status.ACTIVE)).thenReturn(List.of(task));
        when(recordRepository.countEffectiveByDate(anyCollection(), eq(LocalDate.now()))).thenReturn(7L);
        LocalDate monday = LocalDate.now().with(java.time.DayOfWeek.MONDAY);
        when(recordRepository.countEffectiveBetween(anyCollection(), eq(monday), eq(LocalDate.now()))).thenReturn(12L);
        DashboardDtos.StaffDashboard result = (DashboardDtos.StaffDashboard) service.get(admin, null);
        assertEquals(30, result.studentCount());
        assertEquals(5, result.activeHomeworkCount());
        assertEquals(2, result.pendingGradingCount());
        assertEquals(7, result.todayCheckinCount());
        assertEquals(12, result.weekCheckinCount());
    }

    @Test
    void inaccessibleClassIsForbidden() {
        AuthUser teacher = new AuthUser(2L, UserRole.TEACHER, "老师");
        when(accessControl.accessibleClassIds(teacher)).thenReturn(Set.of(1L));
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ApiException.class,
                () -> service.get(teacher, 99L)).getStatus());
    }

    @Test
    void studentWithoutClassAndMultipleClassesGets400() {
        AuthUser student = new AuthUser(3L, UserRole.STUDENT, "学生");
        when(accessControl.accessibleClassIds(student)).thenReturn(Set.of(1L, 2L));
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class,
                () -> service.get(student, null)).getStatus());
    }

    @Test
    void studentCountsPendingAndStreakFromYesterday() {
        AuthUser studentUser = new AuthUser(3L, UserRole.STUDENT, "学生");
        when(accessControl.accessibleClassIds(studentUser)).thenReturn(Set.of(5L));
        StudentEntity student = new StudentEntity();
        student.setId(10L);
        student.setUserId(3L);
        student.setClassId(5L);
        when(studentRepository.findByUserId(3L)).thenReturn(Optional.of(student));
        when(homeworkRepository.findByClassIdsAndStatus(Set.of(5L), Status.PUBLISHED))
                .thenReturn(List.of(new com.zmy.classbuddy.entity.HomeworkEntity(),
                        new com.zmy.classbuddy.entity.HomeworkEntity(), new com.zmy.classbuddy.entity.HomeworkEntity()));
        when(submissionRepository.countSubmittedByStudent(anyCollection(), eq(10L))).thenReturn(1L);
        LocalDate today = LocalDate.now();
        when(recordRepository.findEffectiveDatesByStudent(anyCollection(), eq(10L), any(), eq(today)))
                .thenReturn(List.of(today.minusDays(1), today.minusDays(2), today.minusDays(4)));
        DashboardDtos.StudentDashboard result = (DashboardDtos.StudentDashboard) service.get(studentUser, null);
        assertEquals(2, result.pendingHomeworkCount());
        assertEquals(2, result.currentStreakDays());
    }
}
