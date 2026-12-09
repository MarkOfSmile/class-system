package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.ReportDtos;
import com.zmy.classbuddy.entity.CheckinRecordEntity;
import com.zmy.classbuddy.entity.CheckinTaskEntity;
import com.zmy.classbuddy.entity.PronunciationIssueEntity;
import com.zmy.classbuddy.entity.StudentEntity;
import com.zmy.classbuddy.entity.UserEntity;
import com.zmy.classbuddy.entity.WeeklyReportEntity;
import com.zmy.classbuddy.entity.WeeklyReportItemEntity;
import com.zmy.classbuddy.mapper.CheckinRecordMapper;
import com.zmy.classbuddy.mapper.CheckinTaskMapper;
import com.zmy.classbuddy.mapper.ClassMapper;
import com.zmy.classbuddy.mapper.PronunciationIssueMapper;
import com.zmy.classbuddy.mapper.StudentMapper;
import com.zmy.classbuddy.mapper.UserMapper;
import com.zmy.classbuddy.mapper.WeeklyReportItemMapper;
import com.zmy.classbuddy.mapper.WeeklyReportMapper;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 听读背周报：周三生成初稿、周五定稿。
 * 判定基线（最稳妥）：当周该生该技能有有效打卡即 ✓，无提交 ✗；错词聚合成备注。
 * 老师手工改判置 is_manual=1，刷新时不覆盖。
 */
@Service
@Transactional(readOnly = true)
public class WeeklyReportService {

    private final WeeklyReportMapper reportMapper;
    private final WeeklyReportItemMapper itemMapper;
    private final CheckinTaskMapper taskMapper;
    private final CheckinRecordMapper recordMapper;
    private final PronunciationIssueMapper issueMapper;
    private final StudentMapper studentMapper;
    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final AccessControl accessControl;

    public WeeklyReportService(WeeklyReportMapper reportMapper,
                               WeeklyReportItemMapper itemMapper,
                               CheckinTaskMapper taskMapper,
                               CheckinRecordMapper recordMapper,
                               PronunciationIssueMapper issueMapper,
                               StudentMapper studentMapper,
                               UserMapper userMapper,
                               ClassMapper classMapper,
                               AccessControl accessControl) {
        this.reportMapper = reportMapper;
        this.itemMapper = itemMapper;
        this.taskMapper = taskMapper;
        this.recordMapper = recordMapper;
        this.issueMapper = issueMapper;
        this.studentMapper = studentMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.accessControl = accessControl;
    }

    /** 列出某班周报（学生也可见，终稿后全班可见；初稿仅老师可见）。 */
    public List<ReportDtos.ReportResponse> list(AuthUser user, Long classId) {
        if (classId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "classId 不能为空");
        }
        accessControl.requireClassAccess(user, classId);
        return reportMapper.findByClass(classId).stream()
                // 学生只看终稿；初稿仅老师可见
                .filter(report -> !isStudent(user) || report.isFinal())
                .map(this::toResponse)
                .toList();
    }

    public ReportDtos.ReportResponse get(AuthUser user, Long reportId) {
        WeeklyReportEntity report = requireReport(reportId);
        accessControl.requireClassAccess(user, report.getClassId());
        if (report.isDraft() && isStudent(user)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "初稿仅老师可见");
        }
        return toResponse(report);
    }

    public ReportDtos.ReportResponse getByWeek(AuthUser user, Long classId, LocalDate weekStart) {
        accessControl.requireClassAccess(user, classId);
        LocalDate start = mondayOf(weekStart);
        WeeklyReportEntity report = reportMapper.selectByClassAndWeek(classId, start)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "该周周报尚未生成"));
        return get(user, report.getId());
    }

    /**
     * 生成/重建初稿（幂等）。已有周报时：终稿拒绝覆盖，初稿按当前数据重算但未改判的格子。
     * refresh=true 时把截止日按当天补齐（周三取到周三，周五取到周五）。
     */
    @Transactional
    public ReportDtos.ReportResponse generate(AuthUser user, Long classId, LocalDate weekStart,
                                              String title, boolean refresh) {
        accessControl.requireClassManager(user, classId);
        return generateInternal(classId, weekStart, title, refresh);
    }

    /** 不含权限校验的生成逻辑，供定时任务和对外接口共用。 */
    @Transactional
    public ReportDtos.ReportResponse generateInternal(Long classId, LocalDate weekStart,
                                                      String title, boolean refresh) {
        LocalDate start = mondayOf(weekStart);
        WeeklyReportEntity report = reportMapper.selectByClassAndWeek(classId, start).orElse(null);
        if (report != null && report.isFinal()) {
            throw new ApiException(HttpStatus.CONFLICT, "该周周报已定稿，请先重新打开");
        }
        if (report == null) {
            report = WeeklyReportEntity.create(classId, start, title);
            reportMapper.insert(report);
        } else if (title != null && !title.isBlank()) {
            report.setTitle(title);
            reportMapper.save(report);
        }

        // 周三初稿截止到周三；周五刷新截止到周五（数据按自然周，不跨周）
        LocalDate end = refresh && LocalDate.now().isBefore(start.plusDays(4))
                ? start.plusDays(2)
                : (refresh ? LocalDate.now().isBefore(start.plusDays(7)) ? LocalDate.now() : start.plusDays(6)
                           : start.plusDays(2));
        if (end.isBefore(start)) end = start;
        if (end.isAfter(start.plusDays(6))) end = start.plusDays(6);

        Map<Long, WeeklyReportItemEntity> byStudent = loadItems(report);
        Map<String, Set<Long>> submitted = submittedBySkill(classId, start, end);
        Map<String, Map<Long, List<String>>> issuesBySkill = issuesBySkill(classId, start, end);
        final Long reportId = report.getId();

        for (StudentEntity student : studentMapper.findActiveByClass(classId, Status.ACTIVE)) {
            WeeklyReportItemEntity item = byStudent.computeIfAbsent(student.getId(), id -> {
                WeeklyReportItemEntity created = WeeklyReportItemEntity.create(reportId, id);
                itemMapper.insert(created);
                return created;
            });
            for (String skill : List.of("LISTEN", "READ", "RECITE")) {
                Set<Long> students = submitted.getOrDefault(skill, Set.of());
                String result = students.contains(student.getId())
                        ? WeeklyReportItemEntity.PASS : WeeklyReportItemEntity.FAIL;
                String note = String.join("、", issuesBySkill
                        .getOrDefault(skill, Map.of())
                        .getOrDefault(student.getId(), List.of()));
                item.autoFill(skill, result, note);
            }
            itemMapper.save(item);
        }
        return toResponse(report);
    }

    /** 老师改判：✓/✗/空、错词备注、讲评圈号；改后置 is_manual=1，刷新不覆盖。 */
    @Transactional
    public ReportDtos.ReportResponse updateItem(AuthUser user, Long reportId, Long itemId,
                                                ReportDtos.ItemUpdateRequest request) {
        WeeklyReportEntity report = requireReport(reportId);
        accessControl.requireClassManager(user, report.getClassId());
        WeeklyReportItemEntity item = itemMapper.findByReport(reportId).stream()
                .filter(i -> Objects.equals(i.getId(), itemId))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "周报明细不存在"));
        if (request.listenResult() != null) item.setListenResult(request.listenResult());
        if (request.readResult() != null) item.setReadResult(request.readResult());
        if (request.reciteResult() != null) item.setReciteResult(request.reciteResult());
        if (request.listenNote() != null) item.setListenNote(request.listenNote());
        if (request.readNote() != null) item.setReadNote(request.readNote());
        if (request.reciteNote() != null) item.setReciteNote(request.reciteNote());
        if (request.rankNo() != null) item.setRankNo(request.rankNo());
        item.setManual(true);
        itemMapper.save(item);
        return toResponse(report);
    }

    /** 周五定稿：锁定。终稿后学生可见全班表。 */
    @Transactional
    public ReportDtos.ReportResponse finalize(AuthUser user, Long reportId,
                                              ReportDtos.FinalizeRequest request) {
        WeeklyReportEntity report = requireReport(reportId);
        accessControl.requireClassManager(user, report.getClassId());
        if (report.isFinal()) {
            throw new ApiException(HttpStatus.CONFLICT, "该周周报已定稿");
        }
        report.finalize(user.id(), request == null ? null : request.summary());
        reportMapper.save(report);
        return toResponse(report);
    }

    /** 重新打开：留痕（reopen_count + 时间 + 人）。 */
    @Transactional
    public ReportDtos.ReportResponse reopen(AuthUser user, Long reportId) {
        WeeklyReportEntity report = requireReport(reportId);
        accessControl.requireClassManager(user, report.getClassId());
        if (!report.isFinal()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "只有终稿可以重新打开");
        }
        report.reopen(user.id());
        reportMapper.save(report);
        return toResponse(report);
    }

    /** 定时任务用：为所有活跃班级生成当周初稿，返回生成数量。 */
    @Transactional
    public int generateForAllClasses(LocalDate weekStart, String title, boolean refresh) {
        int count = 0;
        for (com.zmy.classbuddy.entity.ClassEntity clazz
                : classMapper.selectAll().stream()
                    .filter(c -> Status.ACTIVE.equals(c.getStatus())).toList()) {
            try {
                generateInternal(clazz.getId(), weekStart, title, refresh);
                count++;
            } catch (ApiException e) {
                // 已定稿的周报跳过，不覆盖老师成果
                if (e.getStatus() != HttpStatus.CONFLICT) throw e;
            }
        }
        return count;
    }

    private Map<Long, WeeklyReportItemEntity> loadItems(WeeklyReportEntity report) {
        Map<Long, WeeklyReportItemEntity> map = new LinkedHashMap<>();
        for (WeeklyReportItemEntity item : itemMapper.findByReport(report.getId())) {
            map.put(item.getStudentId(), item);
        }
        return map;
    }

    /** 按技能统计当周有有效提交的学生集合。 */
    private Map<String, Set<Long>> submittedBySkill(Long classId, LocalDate start, LocalDate end) {
        List<CheckinTaskEntity> tasks = taskMapper.findActiveByClass(classId, Status.ACTIVE);
        Map<Long, String> skillByTask = tasks.stream()
                .filter(t -> t.getSkill() != null)
                .collect(Collectors.toMap(CheckinTaskEntity::getId, CheckinTaskEntity::getSkill));
        if (skillByTask.isEmpty()) return Map.of();
        List<CheckinRecordEntity> records = recordMapper.findWeekly(skillByTask.keySet(), start, end);
        Map<String, Set<Long>> result = new HashMap<>();
        for (CheckinRecordEntity record : records) {
            if (Status.SUPERSEDED.equals(record.getStatus())) continue;
            String skill = skillByTask.get(record.getTaskId());
            if (skill == null) continue;
            result.computeIfAbsent(skill, k -> new java.util.HashSet<>()).add(record.getStudentId());
        }
        return result;
    }

    /** 错词按 技能 → 学生 → [词...] 聚合。 */
    private Map<String, Map<Long, List<String>>> issuesBySkill(Long classId, LocalDate start, LocalDate end) {
        Map<String, Map<Long, List<String>>> result = new HashMap<>();
        for (String skill : List.of("LISTEN", "READ", "RECITE")) {
            Map<Long, List<String>> byStudent = new HashMap<>();
            for (PronunciationIssueEntity issue
                    : issueMapper.findWeeklyByClassAndSkill(classId, skill, start, end)) {
                if (issue.getStudentId() == null) continue;
                String label = issue.getWord()
                        + (issue.getSuggestion() == null || issue.getSuggestion().isBlank()
                           ? "" : "（" + issue.getSuggestion() + "）");
                byStudent.computeIfAbsent(issue.getStudentId(), k -> new ArrayList<>()).add(label);
            }
            result.put(skill, byStudent);
        }
        return result;
    }

    private WeeklyReportEntity requireReport(Long id) {
        return reportMapper.selectById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "周报不存在"));
    }

    private ReportDtos.ReportResponse toResponse(WeeklyReportEntity report) {
        // 定稿人是 user id，学生姓名要走 students.user_id → users.display_name
        String finalName = null;
        if (report.getFinalBy() != null) {
            finalName = userMapper.selectById(report.getFinalBy())
                    .map(UserEntity::getDisplayName).orElse(null);
        }
        List<WeeklyReportItemEntity> rows = itemMapper.findByReport(report.getId());
        Set<Long> userIds = rows.stream()
                .map(item -> studentMapper.selectById(item.getStudentId()))
                .filter(java.util.Optional::isPresent)
                .map(opt -> opt.get().getUserId())
                .collect(Collectors.toSet());
        Map<Long, String> displayNames = userIds.isEmpty() ? Map.of()
                : userMapper.selectByIds(userIds).stream()
                    .collect(Collectors.toMap(UserEntity::getId,
                            u -> u.getDisplayName() == null ? "" : u.getDisplayName(), (a, b) -> a));
        List<ReportDtos.ItemResponse> items = rows.stream()
                .map(item -> {
                    String name = studentMapper.selectById(item.getStudentId())
                            .map(s -> displayNames.get(s.getUserId())).orElse(null);
                    return ReportDtos.ItemResponse.from(item, name);
                })
                .toList();
        return ReportDtos.ReportResponse.from(report, finalName, items);
    }

    private static boolean isStudent(AuthUser user) {
        return user.role() == com.zmy.classbuddy.entity.UserRole.STUDENT;
    }

    public static LocalDate mondayOf(LocalDate date) {
        LocalDate target = date == null ? LocalDate.now() : date;
        return target.with(DayOfWeek.MONDAY);
    }
}
