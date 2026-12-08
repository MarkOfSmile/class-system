package com.zmy.classbuddy.service;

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
    private final StudentRepository studentRepository;
    private final HomeworkRepository homeworkRepository;
    private final HomeworkSubmissionRepository submissionRepository;
    private final CheckinTaskRepository taskRepository;
    private final CheckinRecordRepository recordRepository;

    public DashboardService(AccessControl accessControl, StudentRepository studentRepository,
                            HomeworkRepository homeworkRepository,
                            HomeworkSubmissionRepository submissionRepository,
                            CheckinTaskRepository taskRepository, CheckinRecordRepository recordRepository) {
        this.accessControl = accessControl;
        this.studentRepository = studentRepository;
        this.homeworkRepository = homeworkRepository;
        this.submissionRepository = submissionRepository;
        this.taskRepository = taskRepository;
        this.recordRepository = recordRepository;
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
        List<Long> taskIds = taskRepository.findActiveByClassIds(classIds, Status.ACTIVE).stream()
                .map(task -> task.getId()).toList();
        List<Long> publishedIds = homeworkRepository.findByClassIdsAndStatus(classIds, Status.PUBLISHED).stream()
                .map(homework -> homework.getId()).toList();
        long studentCount = classIds.stream().mapToLong(id -> studentRepository.countByClassIdAndStatus(id, Status.ACTIVE)).sum();
        long pendingGrading = publishedIds.isEmpty() ? 0
                : submissionRepository.countByHomeworkIdsAndStatus(publishedIds, Status.SUBMITTED);
        return new DashboardDtos.StaffDashboard(studentCount,
                homeworkRepository.countByClassIdInAndStatus(classIds, Status.PUBLISHED),
                pendingGrading,
                taskIds.isEmpty() ? 0 : recordRepository.countEffectiveByDate(taskIds, today),
                taskIds.isEmpty() ? 0 : recordRepository.countEffectiveBetween(taskIds, monday, today));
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
        StudentEntity student = studentRepository.findByUserId(user.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "学生档案不存在"));
        if (!selectedClass.equals(student.getClassId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "学生只能查看自己班级的统计");
        }
        Set<Long> targets = Set.of(student.getClassId());
        LocalDate today = LocalDate.now();
        List<Long> publishedIds = homeworkRepository.findByClassIdsAndStatus(targets, Status.PUBLISHED).stream()
                .map(homework -> homework.getId()).toList();
        long pendingHomework = publishedIds.isEmpty() ? 0
                : publishedIds.size() - submissionRepository.countSubmittedByStudent(publishedIds, student.getId());
        List<Long> taskIds = taskRepository.findActiveByClassIds(targets, Status.ACTIVE).stream()
                .map(task -> task.getId()).toList();
        long checkedTasks = taskIds.isEmpty() ? 0 : recordRepository.countEffectiveByDate(taskIds, today);
        Set<LocalDate> dates = recordRepository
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
