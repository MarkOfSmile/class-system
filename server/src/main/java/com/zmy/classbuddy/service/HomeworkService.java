package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.JsonLists;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.HomeworkDtos;
import com.zmy.classbuddy.entity.HomeworkEntity;
import com.zmy.classbuddy.entity.HomeworkSubmissionEntity;
import com.zmy.classbuddy.entity.StudentEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.repository.HomeworkRepository;
import com.zmy.classbuddy.repository.HomeworkSubmissionRepository;
import com.zmy.classbuddy.repository.StudentRepository;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class HomeworkService {

    private final HomeworkRepository homeworkRepository;
    private final HomeworkSubmissionRepository submissionRepository;
    private final StudentRepository studentRepository;
    private final StudentDirectory studentDirectory;
    private final NotificationService notificationService;
    private final AccessControl accessControl;

    public HomeworkService(HomeworkRepository homeworkRepository,
                           HomeworkSubmissionRepository submissionRepository,
                           StudentRepository studentRepository,
                           StudentDirectory studentDirectory,
                           NotificationService notificationService,
                           AccessControl accessControl) {
        this.homeworkRepository = homeworkRepository;
        this.submissionRepository = submissionRepository;
        this.studentRepository = studentRepository;
        this.studentDirectory = studentDirectory;
        this.notificationService = notificationService;
        this.accessControl = accessControl;
    }

    public List<HomeworkDtos.HomeworkResponse> list(AuthUser user, Long classId, String status) {
        Set<Long> accessible = accessControl.accessibleClassIds(user);
        if (classId != null && !accessible.contains(classId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "无权查看该班级作业");
        }
        Set<Long> targets = classId == null ? accessible : Set.of(classId);
        if (targets.isEmpty()) {
            return List.of();
        }
        List<HomeworkEntity> items = StringUtils.hasText(status)
                ? homeworkRepository.findByClassIdsAndStatus(targets, status.trim().toLowerCase(Locale.ROOT))
                : homeworkRepository.findByClassIds(targets);
        if (user.role() == UserRole.STUDENT) {
            items = items.stream().filter(this::visibleToStudent).toList();
        }
        return items.stream().map(HomeworkDtos.HomeworkResponse::from).toList();
    }

    public HomeworkDtos.HomeworkResponse get(AuthUser user, Long homeworkId) {
        HomeworkEntity homework = findHomework(homeworkId);
        accessControl.requireClassAccess(user, homework.getClassId());
        if (user.role() == UserRole.STUDENT && !visibleToStudent(homework)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "作业不存在或尚未发布");
        }
        return HomeworkDtos.HomeworkResponse.from(homework);
    }

    @Transactional
    public HomeworkDtos.HomeworkResponse create(AuthUser user, HomeworkDtos.CreateHomeworkRequest request) {
        accessControl.requireClassManager(user, request.classId());
        HomeworkEntity entity = new HomeworkEntity();
        entity.setClassId(request.classId());
        entity.setCreatorId(user.id());
        entity.setTitle(request.title());
        entity.setSubject(request.subject());
        entity.setContent(request.content());
        entity.setDeadlineAt(request.deadlineAt());
        entity.setSubmitType(StringUtils.hasText(request.submitType()) ? request.submitType() : "text_image");
        // 助教发布的作业需审核，老师/管理员直接发布
        entity.setStatus(user.role() == UserRole.ASSISTANT ? Status.PENDING_APPROVAL : Status.PUBLISHED);
        entity.setCreatedAt(LocalDateTime.now());
        HomeworkEntity saved = homeworkRepository.save(entity);

        if (Status.PUBLISHED.equals(saved.getStatus())) {
            notifyClassStudents(saved.getClassId(), "新作业：" + saved.getTitle(), saved.getContent());
        }
        return HomeworkDtos.HomeworkResponse.from(saved);
    }

    @Transactional
    public HomeworkDtos.HomeworkResponse review(AuthUser user, Long homeworkId,
                                                HomeworkDtos.ReviewHomeworkRequest request) {
        if (user.role() != UserRole.ADMIN && user.role() != UserRole.TEACHER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅管理员或老师可审批作业");
        }
        HomeworkEntity homework = findHomework(homeworkId);
        accessControl.requireClassAccess(user, homework.getClassId());
        if (!Status.PENDING_APPROVAL.equals(homework.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "只有待审批作业可以审批");
        }
        homework.setStatus(Boolean.TRUE.equals(request.approve()) ? Status.PUBLISHED : Status.REJECTED);
        homework.setReviewComment(request.comment());
        homework.setReviewedBy(user.id());
        homework.setReviewedAt(LocalDateTime.now());
        HomeworkEntity saved = homeworkRepository.save(homework);
        if (Boolean.TRUE.equals(request.approve())) {
            notifyClassStudents(saved.getClassId(), "作业已通过审批：" + saved.getTitle(), saved.getContent());
        } else {
            notificationService.notify(saved.getCreatorId(), Status.HOMEWORK,
                    "作业未通过审批：" + saved.getTitle(), saved.getReviewComment());
        }
        return HomeworkDtos.HomeworkResponse.from(saved);
    }

    @Transactional
    public HomeworkDtos.SubmissionResponse submit(AuthUser user, Long homeworkId,
                                                  HomeworkDtos.SubmitHomeworkRequest request) {
        if (user.role() != UserRole.STUDENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅学生可提交作业");
        }
        HomeworkEntity homework = findHomework(homeworkId);
        accessControl.requireClassAccess(user, homework.getClassId());
        if (!Status.PUBLISHED.equals(homework.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "作业当前不可提交");
        }
        if (homework.getDeadlineAt() != null && LocalDateTime.now().isAfter(homework.getDeadlineAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "作业已截止，无法提交");
        }
        StudentEntity student = studentDirectory.requireOrCreate(user.id(), homework.getClassId());
        HomeworkSubmissionEntity submission = submissionRepository
                .findByHomeworkAndStudent(homework.getId(), student.getId())
                .orElseGet(() -> {
                    HomeworkSubmissionEntity created = new HomeworkSubmissionEntity();
                    created.setHomeworkId(homework.getId());
                    created.setStudentId(student.getId());
                    return created;
                });
        submission.setContent(request.content());
        submission.setImageUrls(JsonLists.toJson(request.imageUrls()));
        submission.setStatus(Status.SUBMITTED);
        submission.setSubmittedAt(LocalDateTime.now());
        submission.setGrade(null);
        submission.setComment(null);
        submission.setGradedBy(null);
        submission.setGradedAt(null);
        HomeworkSubmissionEntity saved = submissionRepository.save(submission);
        return HomeworkDtos.SubmissionResponse.from(saved);
    }

    @Transactional
    public HomeworkDtos.SubmissionResponse grade(AuthUser user, Long submissionId,
                                                 HomeworkDtos.GradeRequest request) {
        accessControl.requireStaff(user);
        HomeworkSubmissionEntity submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "提交记录不存在"));
        HomeworkEntity homework = findHomework(submission.getHomeworkId());
        accessControl.requireClassAccess(user, homework.getClassId());

        submission.setGrade(request.grade());
        submission.setComment(request.comment());
        submission.setGradedBy(user.id());
        submission.setGradedAt(LocalDateTime.now());
        submission.setStatus(Status.GRADED);
        HomeworkSubmissionEntity saved = submissionRepository.save(submission);

        studentRepository.findById(submission.getStudentId()).ifPresent(student ->
                notificationService.notify(student.getUserId(), Status.GRADE,
                        "作业已批改：" + homework.getTitle(), "成绩：" + request.grade()));
        return HomeworkDtos.SubmissionResponse.from(saved);
    }

    private HomeworkEntity findHomework(Long homeworkId) {
        return homeworkRepository.findById(homeworkId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "作业不存在"));
    }

    private boolean visibleToStudent(HomeworkEntity homework) {
        return Status.PUBLISHED.equals(homework.getStatus()) || Status.CLOSED.equals(homework.getStatus());
    }

    private void notifyClassStudents(Long classId, String title, String content) {
        studentRepository.findActiveByClass(classId, Status.ACTIVE).forEach(student ->
                notificationService.notify(student.getUserId(), Status.HOMEWORK, title, content));
    }
}
