package com.zmy.classbuddy;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.CheckinDtos;
import com.zmy.classbuddy.entity.CheckinRecordEntity;
import com.zmy.classbuddy.entity.CheckinTaskEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.repository.CheckinRecordRepository;
import com.zmy.classbuddy.repository.CheckinTaskRepository;
import com.zmy.classbuddy.repository.PronunciationCorrectionRepository;
import com.zmy.classbuddy.repository.StudentRepository;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.service.CheckinQueryService;
import com.zmy.classbuddy.service.StudentDirectory;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckinQueryServiceTest {

    @Mock
    private CheckinTaskRepository taskRepository;
    @Mock
    private CheckinRecordRepository recordRepository;
    @Mock
    private PronunciationCorrectionRepository correctionRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private StudentDirectory studentDirectory;
    @Mock
    private AccessControl accessControl;
    private CheckinQueryService service;

    @BeforeEach
    void setUp() {
        service = new CheckinQueryService(taskRepository, recordRepository, correctionRepository,
                studentRepository, studentDirectory, accessControl);
    }

    @Test
    void listTasksRejectsInaccessibleClass() {
        when(accessControl.accessibleClassIds(org.mockito.ArgumentMatchers.any())).thenReturn(Set.of(1L));
        ApiException error = assertThrows(ApiException.class, () -> service.listTasks(
                new AuthUser(3L, UserRole.STUDENT, "学生"), 2L));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verify(taskRepository, never()).findByClassIds(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void listTasksReturnsEmptyWhenNoAccessibleClass() {
        when(accessControl.accessibleClassIds(org.mockito.ArgumentMatchers.any())).thenReturn(Set.of());
        assertTrue(service.listTasks(new AuthUser(3L, UserRole.STUDENT, "学生"), null).isEmpty());
    }

    @Test
    void listRecordsFiltersStudentOwnRecords() {
        AuthUser student = new AuthUser(3L, UserRole.STUDENT, "学生");
        LocalDate date = LocalDate.of(2026, 12, 8);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task(1L, Status.ACTIVE)));
        when(recordRepository.findByTaskAndDate(1L, date)).thenReturn(List.of(record(1L, 7L), record(2L, 8L)));
        when(studentDirectory.findStudentId(3L)).thenReturn(Optional.of(7L));
        List<CheckinDtos.RecordResponse> records = service.listRecords(student, 1L, date);
        assertEquals(1, records.size());
        assertEquals(7L, records.get(0).studentId());
    }

    @Test
    void requireTaskThrowsNotFound() {
        when(taskRepository.findById(9L)).thenReturn(Optional.empty());
        ApiException error = assertThrows(ApiException.class, () -> service.requireTask(9L));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
        assertEquals("打卡任务不存在", error.getMessage());
    }

    @Test
    void requireParentRecordUsesParentMessage() {
        when(recordRepository.findById(9L)).thenReturn(Optional.empty());
        ApiException error = assertThrows(ApiException.class, () -> service.requireParentRecord(9L));
        assertEquals("父记录不存在", error.getMessage());
    }

    @Test
    void weeklyRequiresClassId() {
        ApiException error = assertThrows(ApiException.class, () -> service.weekly(
                new AuthUser(2L, UserRole.TEACHER, "老师"), null, null));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        verify(accessControl, never()).requireClassAccess(org.mockito.ArgumentMatchers.any(), anyLong());
    }

    private CheckinTaskEntity task(Long id, String status) {
        CheckinTaskEntity task = CheckinTaskEntity.create(5L, 2L, "朗读", null, null, null, null);
        task.setId(id);
        task.setStatus(status);
        return task;
    }

    private CheckinRecordEntity record(Long id, Long studentId) {
        CheckinRecordEntity record = CheckinRecordEntity.create(1L, studentId, LocalDate.of(2026, 12, 8), null, 1);
        record.setId(id);
        record.submit("a.mp3", "[]", null, java.time.LocalDateTime.now());
        return record;
    }
}
