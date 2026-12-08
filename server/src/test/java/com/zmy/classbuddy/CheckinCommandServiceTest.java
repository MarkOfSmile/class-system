package com.zmy.classbuddy;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.CheckinDtos;
import com.zmy.classbuddy.entity.CheckinRecordEntity;
import com.zmy.classbuddy.entity.CheckinTaskEntity;
import com.zmy.classbuddy.entity.PronunciationCorrectionEntity;
import com.zmy.classbuddy.entity.StudentEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.repository.CheckinRecordRepository;
import com.zmy.classbuddy.repository.CheckinTaskRepository;
import com.zmy.classbuddy.repository.PronunciationCorrectionRepository;
import com.zmy.classbuddy.repository.StudentRepository;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.service.CheckinCommandService;
import com.zmy.classbuddy.service.CheckinQueryService;
import com.zmy.classbuddy.service.NotificationService;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckinCommandServiceTest {

    @Mock
    private CheckinQueryService checkinQueryService;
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
    private NotificationService notificationService;
    @Mock
    private AccessControl accessControl;
    private CheckinCommandService service;

    @BeforeEach
    void setUp() {
        service = new CheckinCommandService(checkinQueryService, taskRepository, recordRepository,
                correctionRepository, studentRepository, studentDirectory, notificationService, accessControl);
    }

    @Test
    void createTaskAppliesDefaultsThroughEntityFactory() {
        when(taskRepository.save(any(CheckinTaskEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CheckinDtos.TaskResponse response = service.createTask(
                new AuthUser(2L, UserRole.TEACHER, "老师"),
                new CheckinDtos.CreateTaskRequest(5L, "朗读", null, "读课文", null, "weekly"));
        assertEquals("reading", response.taskType());
        assertEquals("audio", response.submitType());
        assertEquals("WEEKLY", response.cycle());
        assertEquals(Status.ACTIVE, response.status());
    }

    @Test
    void createRecordRejectsNonStudent() {
        ApiException error = assertThrows(ApiException.class, () -> service.createRecord(
                new AuthUser(2L, UserRole.TEACHER, "老师"),
                new CheckinDtos.CreateRecordRequest(1L, null, "a.mp3", List.of(), null, null)));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verify(recordRepository, never()).save(any());
    }

    @Test
    void createRecordRejectsClosedTask() {
        when(checkinQueryService.requireTask(1L)).thenReturn(task(1L, Status.INACTIVE));
        ApiException error = assertThrows(ApiException.class, () -> service.createRecord(
                new AuthUser(3L, UserRole.STUDENT, "学生"),
                new CheckinDtos.CreateRecordRequest(1L, null, "a.mp3", List.of(), null, null)));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        verify(studentDirectory, never()).requireOrCreate(anyLong(), anyLong());
    }

    @Test
    void createRecordFirstRoundSubmits() {
        when(checkinQueryService.requireTask(1L)).thenReturn(task(1L, Status.ACTIVE));
        when(studentDirectory.requireOrCreate(3L, 5L)).thenReturn(student(7L));
        when(recordRepository.findByKey(1L, 7L, LocalDate.of(2026, 12, 8), 1)).thenReturn(Optional.empty());
        when(recordRepository.save(any(CheckinRecordEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CheckinDtos.RecordResponse response = service.createRecord(
                new AuthUser(3L, UserRole.STUDENT, "学生"),
                new CheckinDtos.CreateRecordRequest(1L, LocalDate.of(2026, 12, 8), "a.mp3", List.of(), "备注", null));

        assertEquals(1, response.round());
        assertEquals(Status.SUBMITTED, response.status());
        assertEquals("a.mp3", response.audioUrl());
    }

    @Test
    void createRecordSupersedesParentAndIncrementsRound() {
        LocalDate date = LocalDate.of(2026, 12, 8);
        CheckinRecordEntity parent = CheckinRecordEntity.create(1L, 7L, date, null, 1);
        parent.setId(10L);
        parent.submit("a.mp3", "[]", null, java.time.LocalDateTime.now());

        when(checkinQueryService.requireTask(1L)).thenReturn(task(1L, Status.ACTIVE));
        when(studentDirectory.requireOrCreate(3L, 5L)).thenReturn(student(7L));
        when(checkinQueryService.requireParentRecord(10L)).thenReturn(parent);
        when(recordRepository.findByKey(1L, 7L, date, 2)).thenReturn(Optional.empty());
        when(recordRepository.save(any(CheckinRecordEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CheckinDtos.RecordResponse response = service.createRecord(
                new AuthUser(3L, UserRole.STUDENT, "学生"),
                new CheckinDtos.CreateRecordRequest(1L, date, "b.mp3", List.of(), null, 10L));

        assertEquals(2, response.round());
        assertEquals(Status.SUBMITTED, response.status());
        assertEquals(10L, response.parentRecordId());
        assertEquals(Status.SUPERSEDED, parent.getStatus());
    }

    @Test
    void createRecordRejectsParentFromAnotherTask() {
        LocalDate date = LocalDate.of(2026, 12, 8);
        CheckinRecordEntity parent = CheckinRecordEntity.create(2L, 7L, date, null, 1);
        parent.setId(10L);
        parent.submit("a.mp3", "[]", null, java.time.LocalDateTime.now());

        when(checkinQueryService.requireTask(1L)).thenReturn(task(1L, Status.ACTIVE));
        when(studentDirectory.requireOrCreate(3L, 5L)).thenReturn(student(7L));
        when(checkinQueryService.requireParentRecord(10L)).thenReturn(parent);

        ApiException error = assertThrows(ApiException.class, () -> service.createRecord(
                new AuthUser(3L, UserRole.STUDENT, "学生"),
                new CheckinDtos.CreateRecordRequest(1L, date, "b.mp3", List.of(), null, 10L)));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        assertEquals(Status.SUBMITTED, parent.getStatus());
    }

    @Test
    void addCorrectionNotifiesStudent() {
        CheckinRecordEntity record = CheckinRecordEntity.create(1L, 7L, LocalDate.of(2026, 12, 8), null, 2);
        record.setId(3L);
        when(checkinQueryService.requireRecord(3L)).thenReturn(record);
        when(checkinQueryService.requireTask(1L)).thenReturn(task(1L, Status.ACTIVE));
        when(correctionRepository.save(any(PronunciationCorrectionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(studentRepository.findById(7L)).thenReturn(Optional.of(student(7L)));

        CheckinDtos.CorrectionResponse response = service.addCorrection(
                new AuthUser(2L, UserRole.TEACHER, "老师"), 3L,
                new CheckinDtos.CreateCorrectionRequest("t.mp3", "注意 th 发音"));

        assertEquals(2, response.round());
        assertEquals("注意 th 发音", response.tip());
        verify(notificationService).notify(99L, Status.CORRECTION, "收到一条发音纠正", "注意 th 发音");
    }

    private CheckinTaskEntity task(Long id, String status) {
        CheckinTaskEntity task = CheckinTaskEntity.create(5L, 2L, "朗读", null, null, null, null);
        task.setId(id);
        task.setStatus(status);
        return task;
    }

    private StudentEntity student(Long id) {
        StudentEntity student = new StudentEntity();
        student.setId(id);
        student.setUserId(99L);
        student.setClassId(5L);
        return student;
    }
}
