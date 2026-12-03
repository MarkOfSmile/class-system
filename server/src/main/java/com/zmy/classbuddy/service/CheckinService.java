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
import org.springframework.util.StringUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CheckinService {

    private final CheckinTaskRepository taskRepository;
    private final CheckinRecordRepository recordRepository;
    private final PronunciationCorrectionRepository correctionRepository;
    private final StudentRepository studentRepository;
    private final StudentDirectory studentDirectory;
    private final NotificationService notificationService;
    private final AccessControl accessControl;

    public CheckinService(CheckinTaskRepository taskRepository,
                          CheckinRecordRepository recordRepository,
                          PronunciationCorrectionRepository correctionRepository,
                          StudentRepository studentRepository,
                          StudentDirectory studentDirectory,
                          NotificationService notificationService,
                          AccessControl accessControl) {
        this.taskRepository = taskRepository;
        this.recordRepository = recordRepository;
        this.correctionRepository = correctionRepository;
        this.studentRepository = studentRepository;
        this.studentDirectory = studentDirectory;
        this.notificationService = notificationService;
        this.accessControl = accessControl;
    }

    public List<CheckinDtos.TaskResponse> listTasks(AuthUser user, Long classId) {
        Set<Long> accessible = accessControl.accessibleClassIds(user);
        if (classId != null && !accessible.contains(classId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "无权查看该班级打卡任务");
        }
        Set<Long> targets = classId == null ? accessible : Set.of(classId);
        if (targets.isEmpty()) {
            return List.of();
        }
        return taskRepository.findByClassIds(targets).stream()
                .map(CheckinDtos.TaskResponse::from)
                .toList();
    }

    @Transactional
    public CheckinDtos.TaskResponse createTask(AuthUser user, CheckinDtos.CreateTaskRequest request) {
        accessControl.requireClassManager(user, request.classId());
        CheckinTaskEntity entity = new CheckinTaskEntity();
        entity.setClassId(request.classId());
        entity.setCreatorId(user.id());
        entity.setTitle(request.title());
        entity.setTaskType(StringUtils.hasText(request.taskType()) ? request.taskType() : "reading");
        entity.setRequirement(request.requirement());
        entity.setSubmitType(StringUtils.hasText(request.submitType()) ? request.submitType() : "audio");
        entity.setCycle(StringUtils.hasText(request.cycle()) ? request.cycle().toUpperCase() : "DAILY");
        entity.setStatus(Status.ACTIVE);
        entity.setCreatedAt(LocalDateTime.now());
        return CheckinDtos.TaskResponse.from(taskRepository.save(entity));
    }

    public List<CheckinDtos.RecordResponse> listRecords(AuthUser user, Long taskId, LocalDate date) {
        CheckinTaskEntity task = findTask(taskId);
        accessControl.requireClassAccess(user, task.getClassId());
        List<CheckinRecordEntity> records = date == null
                ? recordRepository.findByTask(taskId)
                : recordRepository.findByTaskAndDate(taskId, date);
        if (user.role() == UserRole.STUDENT) {
            Long studentId = studentDirectory.findStudentId(user.id()).orElse(null);
            if (studentId == null) {
                return List.of();
            }
            records = records.stream()
                    .filter(record -> Objects.equals(record.getStudentId(), studentId))
                    .toList();
        }
        return records.stream().map(CheckinDtos.RecordResponse::from).toList();
    }

    @Transactional
    public CheckinDtos.RecordResponse createRecord(AuthUser user, CheckinDtos.CreateRecordRequest request) {
        if (user.role() != UserRole.STUDENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅学生可提交打卡记录");
        }
        CheckinTaskEntity task = findTask(request.taskId());
        accessControl.requireClassAccess(user, task.getClassId());
        if (!Status.ACTIVE.equals(task.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "打卡任务已关闭");
        }
        LocalDate date = request.checkinDate() == null ? LocalDate.now() : request.checkinDate();
        StudentEntity student = studentDirectory.requireOrCreate(user.id(), task.getClassId());

        int round;
        Long parentRecordId = request.parentRecordId();
        if (parentRecordId == null) {
            round = CheckinRounds.firstRound();
        } else {
            CheckinRecordEntity parent = recordRepository.findById(parentRecordId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "父记录不存在"));
            if (!Objects.equals(parent.getTaskId(), task.getId())
                    || !Objects.equals(parent.getStudentId(), student.getId())
                    || !Objects.equals(parent.getCheckinDate(), date)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "父记录与本次打卡的任务/学生/日期不匹配");
            }
            round = CheckinRounds.nextRound(parent.getRound());
            parent.setStatus(Status.SUPERSEDED);
            recordRepository.save(parent);
        }
        if (recordRepository.findByKey(task.getId(), student.getId(), date, round).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "该轮打卡记录已存在");
        }

        CheckinRecordEntity entity = new CheckinRecordEntity();
        entity.setTaskId(task.getId());
        entity.setStudentId(student.getId());
        entity.setCheckinDate(date);
        entity.setAudioUrl(request.audioUrl());
        entity.setImageUrls(JsonLists.toJson(request.imageUrls()));
        entity.setNote(request.note());
        entity.setParentRecordId(parentRecordId);
        entity.setRound(round);
        entity.setStatus(Status.SUBMITTED);
        entity.setCreatedAt(LocalDateTime.now());
        return CheckinDtos.RecordResponse.from(recordRepository.save(entity));
    }

    @Transactional
    public CheckinDtos.CorrectionResponse addCorrection(AuthUser user, Long recordId,
                                                        CheckinDtos.CreateCorrectionRequest request) {
        CheckinRecordEntity record = findRecord(recordId);
        CheckinTaskEntity task = findTask(record.getTaskId());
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

    public CheckinDtos.ChainResponse chain(AuthUser user, Long recordId) {
        CheckinRecordEntity current = findRecord(recordId);
        CheckinTaskEntity task = findTask(current.getTaskId());
        accessControl.requireClassAccess(user, task.getClassId());
        if (user.role() == UserRole.STUDENT) {
            Long studentId = studentDirectory.findStudentId(user.id())
                    .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "学生档案不存在"));
            if (!Objects.equals(studentId, current.getStudentId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "只能查看自己的打卡链");
            }
        }
        // 唯一约束 (task_id, student_id, checkin_date, round) 保证这些记录属于同一条重录链
        List<CheckinRecordEntity> chain = recordRepository.findChain(
                current.getTaskId(), current.getStudentId(), current.getCheckinDate());
        List<Long> recordIds = chain.stream().map(CheckinRecordEntity::getId).toList();
        Map<Long, List<CheckinDtos.CorrectionResponse>> corrections = recordIds.isEmpty()
                ? Map.of()
                : correctionRepository.findByRecordIds(recordIds).stream()
                .collect(Collectors.groupingBy(PronunciationCorrectionEntity::getRecordId,
                        Collectors.mapping(CheckinDtos.CorrectionResponse::from, Collectors.toList())));
        List<CheckinDtos.ChainNode> nodes = chain.stream()
                .map(record -> new CheckinDtos.ChainNode(CheckinDtos.RecordResponse.from(record),
                        corrections.getOrDefault(record.getId(), List.of())))
                .toList();
        Long rootId = chain.isEmpty() ? null : chain.get(0).getId();
        return new CheckinDtos.ChainResponse(rootId, current.getTaskId(), current.getStudentId(),
                current.getCheckinDate(), nodes);
    }

    public CheckinDtos.WeeklyResponse weekly(AuthUser user, Long classId, LocalDate weekStart) {
        if (classId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "classId 不能为空");
        }
        accessControl.requireClassAccess(user, classId);
        LocalDate start = (weekStart == null ? LocalDate.now() : weekStart).with(DayOfWeek.MONDAY);
        LocalDate end = start.plusDays(6);

        List<CheckinTaskEntity> tasks = taskRepository.findActiveByClass(classId, Status.ACTIVE);
        List<Long> taskIds = tasks.stream().map(CheckinTaskEntity::getId).toList();
        boolean studentView = user.role() == UserRole.STUDENT;
        Long ownStudentId = studentView ? studentDirectory.findStudentId(user.id()).orElse(null) : null;
        long studentCount = studentView
                ? (ownStudentId == null ? 0L : 1L)
                : studentRepository.findActiveByClass(classId, Status.ACTIVE).size();

        List<CheckinRecordEntity> records = taskIds.isEmpty()
                ? List.of()
                : recordRepository.findWeekly(taskIds, start, end);
        if (studentView) {
            records = records.stream()
                    .filter(record -> Objects.equals(record.getStudentId(), ownStudentId))
                    .toList();
        }
        Set<String> submittedKeys = records.stream()
                .filter(record -> !Status.SUPERSEDED.equals(record.getStatus()))
                .map(record -> record.getCheckinDate() + "|" + record.getTaskId() + "|" + record.getStudentId())
                .collect(Collectors.toSet());

        List<CheckinDtos.DailyStat> days = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = start.plusDays(i);
            long taskCount = tasks.stream()
                    .filter(task -> !"WEEKLY".equalsIgnoreCase(task.getCycle()) || day.equals(start))
                    .count();
            long expected = taskCount * studentCount;
            String prefix = day + "|";
            long submitted = submittedKeys.stream().filter(key -> key.startsWith(prefix)).count();
            days.add(new CheckinDtos.DailyStat(day, taskCount, expected, submitted,
                    Math.max(0, expected - submitted)));
        }
        return new CheckinDtos.WeeklyResponse(classId, start, end, studentCount, days);
    }

    private CheckinTaskEntity findTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "打卡任务不存在"));
    }

    private CheckinRecordEntity findRecord(Long recordId) {
        return recordRepository.findById(recordId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "打卡记录不存在"));
    }
}
