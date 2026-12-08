package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.DashboardDtos;
import com.zmy.classbuddy.entity.StudentEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.mapper.CheckinRecordMapper;
import com.zmy.classbuddy.mapper.CheckinTaskMapper;
import com.zmy.classbuddy.mapper.HomeworkMapper;
import com.zmy.classbuddy.mapper.HomeworkSubmissionMapper;
import com.zmy.classbuddy.mapper.StudentMapper;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final AccessControl accessControl;
    private final StudentMapper studentMapper;
    private final HomeworkMapper homeworkMapper;
    private final HomeworkSubmissionMapper submissionMapper;
    private final CheckinTaskMapper taskMapper;
    private final CheckinRecordMapper recordMapper;

    public DashboardService(AccessControl accessControl, StudentMapper studentMapper,
                            HomeworkMapper homeworkMapper,
                            HomeworkSubmissionMapper submissionMapper,
                            CheckinTaskMapper taskMapper, CheckinRecordMapper recordMapper) {
        this.accessControl = accessControl;
        this.studentMapper = studentMapper;
        this.homeworkMapper = homeworkMapper;
        this.submissionMapper = submissionMapper;
        this.taskMapper = taskMapper;
        this.recordMapper = recordMapper;
    }

    public DashboardDtos.DashboardResponse get(AuthUser user, Long classId) {
        Set<Long> accessible = accessControl.accessibleClassIds(user);
        if (classId != null && !accessible.contains(classId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "无权访问该班级");
        }
        if (user.role() == UserRole.STUDENT) {
            return studentDashboard(user, classId, accessible);
        }
        Set<Long> targets = classId == null ? accessible : Set.of(classId);
        return staffDashboard(targets);
    }

    private DashboardDtos.StaffDashboard staffDashboard(Set<Long> classIds) {
        if (classIds.isEmpty()) {
            return new DashboardDtos.StaffDashboard(0, 0, 0, 0, 0);
        }
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(DayOfWeek.MONDAY);
        List<Long> taskIds = taskMapper.findActiveByClassIds(classIds, Status.ACTIVE).stream()
                .map(task -> task.getId()).toList();
        List<Long> publishedIds = homeworkMapper.findByClassIdsAndStatus(classIds, Status.PUBLISHED).stream()
                .map(homework -> homework.getId()).toList();
        long studentCount = classIds.stream().mapToLong(id -> studentMapper.countByClassIdAndStatus(id, Status.ACTIVE)).sum();
        long pendingGrading = publishedIds.isEmpty() ? 0
                : submissionMapper.countByHomeworkIdsAndStatus(publishedIds, Status.SUBMITTED);
        return new DashboardDtos.StaffDashboard(studentCount,
                homeworkMapper.countByClassIdInAndStatus(classIds, Status.PUBLISHED),
                pendingGrading,
                taskIds.isEmpty() ? 0 : recordMapper.countEffectiveByDate(taskIds, today),
                taskIds.isEmpty() ? 0 : recordMapper.countEffectiveBetween(taskIds, monday, today));
    }

    private DashboardDtos.StudentDashboard studentDashboard(AuthUser user, Long classId, Set<Long> accessible) {
        Long selectedClass = classId;
        if (selectedClass == null) {
            if (accessible.size() > 1) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "访问多个班级时必须指定 classId");
            }
            if (accessible.isEmpty()) {
                throw new ApiException(HttpStatus.FORBIDDEN, "无可访问班级");
            }
            selectedClass = accessible.iterator().next();
        }
        StudentEntity student = studentMapper.findByUserId(user.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "学生档案不存在"));
        if (!selectedClass.equals(student.getClassId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "学生只能查看自己班级的统计");
        }
        Set<Long> targets = Set.of(student.getClassId());
        LocalDate today = LocalDate.now();
        List<Long> publishedIds = homeworkMapper.findByClassIdsAndStatus(targets, Status.PUBLISHED).stream()
                .map(homework -> homework.getId()).toList();
        long pendingHomework = publishedIds.isEmpty() ? 0
                : publishedIds.size() - submissionMapper.countSubmittedByStudent(publishedIds, student.getId());
        List<Long> taskIds = taskMapper.findActiveByClassIds(targets, Status.ACTIVE).stream()
                .map(task -> task.getId()).toList();
        long checkedTasks = taskIds.isEmpty() ? 0 : recordMapper.countEffectiveByDate(taskIds, today);
        Set<LocalDate> dates = recordMapper
                .findEffectiveDatesByStudent(taskIds, student.getId(), today.minusDays(366), today).stream()
                .collect(Collectors.toSet());
        return new DashboardDtos.StudentDashboard(pendingHomework, taskIds.size(), checkedTasks, streak(dates, today));
    }

    private int streak(Set<LocalDate> dates, LocalDate today) {
        LocalDate cursor = dates.contains(today) ? today : today.minusDays(1);
        int count = 0;
        while (dates.contains(cursor)) {
            count++;
            cursor = cursor.minusDays(1);
        }
        return count;
    }
}
