package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.CheckinRounds;
import com.zmy.classbuddy.common.JsonLists;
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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/** 打卡写操作：建任务、打卡/重录、发音纠正。 */
@Service
public class CheckinCommandService {

    private final CheckinQueryService checkinQueryService;
    private final CheckinTaskRepository taskRepository;
    private final CheckinRecordRepository recordRepository;
    private final PronunciationCorrectionRepository correctionRepository;
    private final StudentRepository studentRepository;
    private final StudentDirectory studentDirectory;
    private final NotificationService notificationService;
    private final AccessControl accessControl;

    public CheckinCommandService(CheckinQueryService checkinQueryService,
                                 CheckinTaskRepository taskRepository,
                                 CheckinRecordRepository recordRepository,
                                 PronunciationCorrectionRepository correctionRepository,
                                 StudentRepository studentRepository,
                                 StudentDirectory studentDirectory,
                                 NotificationService notificationService,
                                 AccessControl accessControl) {
        this.checkinQueryService = checkinQueryService;
        this.taskRepository = taskRepository;
        this.recordRepository = recordRepository;
        this.correctionRepository = correctionRepository;
        this.studentRepository = studentRepository;
        this.studentDirectory = studentDirectory;
        this.notificationService = notificationService;
        this.accessControl = accessControl;
    }

    @Transactional
    public CheckinDtos.TaskResponse createTask(AuthUser user, CheckinDtos.CreateTaskRequest request) {
        accessControl.requireClassManager(user, request.classId());
        CheckinTaskEntity entity = CheckinTaskEntity.create(request.classId(), user.id(), request.title(),
                request.taskType(), request.requirement(), request.submitType(), request.cycle());
        return CheckinDtos.TaskResponse.from(taskRepository.save(entity));
    }

    @Transactional
    public CheckinDtos.RecordResponse createRecord(AuthUser user, CheckinDtos.CreateRecordRequest request) {
        if (user.role() != UserRole.STUDENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅学生可提交打卡记录");
        }
        CheckinTaskEntity task = checkinQueryService.requireTask(request.taskId());
        accessControl.requireClassAccess(user, task.getClassId());
        if (!task.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "打卡任务已关闭");
        }
        LocalDate date = request.checkinDate() == null ? LocalDate.now() : request.checkinDate();
        StudentEntity student = studentDirectory.requireOrCreate(user.id(), task.getClassId());

        int round;
        Long parentRecordId = request.parentRecordId();
        if (parentRecordId == null) {
            round = CheckinRounds.firstRound();
        } else {
            CheckinRecordEntity parent = checkinQueryService.requireParentRecord(parentRecordId);
            if (!Objects.equals(parent.getTaskId(), task.getId())
                    || !Objects.equals(parent.getStudentId(), student.getId())
                    || !Objects.equals(parent.getCheckinDate(), date)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "父记录与本次打卡的任务/学生/日期不匹配");
            }
            round = CheckinRounds.nextRound(parent.getRound());
            parent.supersede();
            recordRepository.save(parent);
        }
        if (recordRepository.findByKey(task.getId(), student.getId(), date, round).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "该轮打卡记录已存在");
        }

        CheckinRecordEntity entity = CheckinRecordEntity.create(task.getId(), student.getId(), date,
                parentRecordId, round);
        String imageUrls = JsonLists.toJson(request.imageUrls());
        if (parentRecordId == null) {
            entity.submit(request.audioUrl(), imageUrls, request.note(), LocalDateTime.now());
        } else {
            entity.correct(request.audioUrl(), imageUrls, request.note(), LocalDateTime.now());
        }
        return CheckinDtos.RecordResponse.from(recordRepository.save(entity));
    }

    @Transactional
    public CheckinDtos.CorrectionResponse addCorrection(AuthUser user, Long recordId,
                                                        CheckinDtos.CreateCorrectionRequest request) {
        CheckinRecordEntity record = checkinQueryService.requireRecord(recordId);
        CheckinTaskEntity task = checkinQueryService.requireTask(record.getTaskId());
        accessControl.requireStaff(user);
        accessControl.requireClassAccess(user, task.getClassId());

        PronunciationCorrectionEntity entity = new PronunciationCorrectionEntity();
        entity.setRecordId(record.getId());
        entity.setCorrectorId(user.id());
        entity.setAudioUrl(request.audioUrl());
        entity.setTip(request.tip());
        entity.setRound(record.getRound());
        entity.setRead(false);
        entity.setCreatedAt(LocalDateTime.now());
        PronunciationCorrectionEntity saved = correctionRepository.save(entity);

        studentRepository.findById(record.getStudentId()).ifPresent(student ->
                notificationService.notify(student.getUserId(), Status.CORRECTION,
                        "收到一条发音纠正", request.tip()));
        return CheckinDtos.CorrectionResponse.from(saved);
    }
}
