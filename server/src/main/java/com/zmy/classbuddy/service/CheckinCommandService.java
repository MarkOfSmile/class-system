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
import com.zmy.classbuddy.mapper.CheckinRecordMapper;
import com.zmy.classbuddy.mapper.CheckinTaskMapper;
import com.zmy.classbuddy.mapper.PronunciationCorrectionMapper;
import com.zmy.classbuddy.mapper.StudentMapper;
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
    private final CheckinTaskMapper taskMapper;
    private final CheckinRecordMapper recordMapper;
    private final PronunciationCorrectionMapper correctionMapper;
    private final StudentMapper studentMapper;
    private final StudentDirectory studentDirectory;
    private final NotificationService notificationService;
    private final AccessControl accessControl;

    public CheckinCommandService(CheckinQueryService checkinQueryService,
                                 CheckinTaskMapper taskMapper,
                                 CheckinRecordMapper recordMapper,
                                 PronunciationCorrectionMapper correctionMapper,
                                 StudentMapper studentMapper,
                                 StudentDirectory studentDirectory,
                                 NotificationService notificationService,
                                 AccessControl accessControl) {
        this.checkinQueryService = checkinQueryService;
        this.taskMapper = taskMapper;
        this.recordMapper = recordMapper;
        this.correctionMapper = correctionMapper;
        this.studentMapper = studentMapper;
        this.studentDirectory = studentDirectory;
        this.notificationService = notificationService;
        this.accessControl = accessControl;
    }

    @Transactional
    public CheckinDtos.TaskResponse createTask(AuthUser user, CheckinDtos.CreateTaskRequest request) {
        accessControl.requireClassManager(user, request.classId());
        CheckinTaskEntity entity = CheckinTaskEntity.create(request.classId(), user.id(), request.title(),
                request.taskType(), request.requirement(), request.submitType(), request.cycle());
        // 教材音频 + 技能类型（P1）：技能缺省沿用任务的 taskType 兼容旧逻辑，写任务类型不进周报
        entity.setTextbookAudioId(request.textbookAudioId());
        entity.setSkill(request.skill() == null || request.skill().isBlank()
                ? null : com.zmy.classbuddy.entity.TextbookAudioEntity.normalizeSkill(request.skill()));
        entity.setPageRef(request.pageRef());
        return CheckinDtos.TaskResponse.from(taskMapper.save(entity));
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
            recordMapper.save(parent);
        }
        if (recordMapper.findByKey(task.getId(), student.getId(), date, round).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "该轮打卡记录已存在");
        }

        CheckinRecordEntity entity = CheckinRecordEntity.create(task.getId(), student.getId(), date,
                parentRecordId, round);
        // 转写与时长（P1）：一期人工录入，二期 ASR 回填同一字段
        entity.setTranscript(request.transcript());
        entity.setDurationSec(request.durationSec());
        entity.setRecognizeStatus(request.transcript() == null || request.transcript().isBlank()
                ? "MANUAL" : "DONE");
        String imageUrls = JsonLists.toJson(request.imageUrls());
        if (parentRecordId == null) {
            entity.submit(request.audioUrl(), imageUrls, request.note(), LocalDateTime.now());
        } else {
            entity.correct(request.audioUrl(), imageUrls, request.note(), LocalDateTime.now());
        }
        return CheckinDtos.RecordResponse.from(recordMapper.save(entity));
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
        PronunciationCorrectionEntity saved = correctionMapper.save(entity);

        studentMapper.selectById(record.getStudentId()).ifPresent(student ->
                notificationService.notify(student.getUserId(), Status.CORRECTION,
                        "收到一条发音纠正", request.tip()));
        return CheckinDtos.CorrectionResponse.from(saved);
    }
}
