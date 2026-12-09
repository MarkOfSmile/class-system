package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.JsonLists;
import com.zmy.classbuddy.common.Status;
import com.zmy.classbuddy.dto.HomeworkDtos;
import com.zmy.classbuddy.entity.HomeworkEntity;
import com.zmy.classbuddy.entity.HomeworkSubmissionEntity;
import com.zmy.classbuddy.entity.StudentEntity;
import com.zmy.classbuddy.entity.TextbookAudioEntity;
import com.zmy.classbuddy.entity.UserRole;
import com.zmy.classbuddy.mapper.HomeworkMapper;
import com.zmy.classbuddy.mapper.HomeworkSubmissionMapper;
import com.zmy.classbuddy.mapper.StudentMapper;
import com.zmy.classbuddy.security.AccessControl;
import com.zmy.classbuddy.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/** 作业写操作：发布、审批、提交、批改。 */
@Service
public class HomeworkCommandService {

    private final HomeworkQueryService homeworkQueryService;
    private final HomeworkMapper homeworkMapper;
    private final HomeworkSubmissionMapper submissionMapper;
    private final StudentMapper studentMapper;
    private final StudentDirectory studentDirectory;
    private final NotificationService notificationService;
    private final AccessControl accessControl;

    public HomeworkCommandService(HomeworkQueryService homeworkQueryService,
                                  HomeworkMapper homeworkMapper,
                                  HomeworkSubmissionMapper submissionMapper,
                                  StudentMapper studentMapper,
                                  StudentDirectory studentDirectory,
                                  NotificationService notificationService,
                                  AccessControl accessControl) {
        this.homeworkQueryService = homeworkQueryService;
        this.homeworkMapper = homeworkMapper;
        this.submissionMapper = submissionMapper;
        this.studentMapper = studentMapper;
        this.studentDirectory = studentDirectory;
        this.notificationService = notificationService;
        this.accessControl = accessControl;
    }

    @Transactional
    public HomeworkDtos.HomeworkResponse create(AuthUser user, HomeworkDtos.CreateHomeworkRequest request) {
        accessControl.requireClassManager(user, request.classId());
        String submitType = StringUtils.hasText(request.submitType()) ? request.submitType() : "text_image";
        // 助教发布的作业需审核，老师/管理员直接发布
        HomeworkEntity entity = HomeworkEntity.create(request.classId(), user.id(), request.title(),
                request.subject(), request.content(), request.deadlineAt(), submitType,
                user.role() == UserRole.ASSISTANT);
        // 教材音频与技能类型（P1）：未关联时保持 null，兼容旧作业
        entity.setTextbookAudioId(request.textbookAudioId());
        entity.setSkill(request.skill() == null || request.skill().isBlank()
                ? null : TextbookAudioEntity.normalizeSkill(request.skill()));
        entity.setCreatedAt(LocalDateTime.now());
        HomeworkEntity saved = homeworkMapper.save(entity);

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
        HomeworkEntity homework = homeworkQueryService.requireHomework(homeworkId);
        accessControl.requireClassAccess(user, homework.getClassId());
        homework.review(Boolean.TRUE.equals(request.approve()), user.id(), request.comment(), LocalDateTime.now());
        HomeworkEntity saved = homeworkMapper.save(homework);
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
        HomeworkEntity homework = homeworkQueryService.requireHomework(homeworkId);
        accessControl.requireClassAccess(user, homework.getClassId());
        homework.checkSubmittable(LocalDateTime.now());
        StudentEntity student = studentDirectory.requireOrCreate(user.id(), homework.getClassId());
        HomeworkSubmissionEntity submission = submissionMapper
                .findByHomeworkAndStudent(homework.getId(), student.getId())
                .orElseGet(() -> {
                    HomeworkSubmissionEntity created = new HomeworkSubmissionEntity();
                    created.setHomeworkId(homework.getId());
                    created.setStudentId(student.getId());
                    return created;
                });
        submission.submit(request.content(), JsonLists.toJson(request.imageUrls()), LocalDateTime.now());
        HomeworkSubmissionEntity saved = submissionMapper.save(submission);
        return HomeworkDtos.SubmissionResponse.from(saved);
    }

    @Transactional
    public HomeworkDtos.SubmissionResponse grade(AuthUser user, Long submissionId,
                                                 HomeworkDtos.GradeRequest request) {
        accessControl.requireStaff(user);
        HomeworkSubmissionEntity submission = submissionMapper.selectById(submissionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "提交记录不存在"));
        HomeworkEntity homework = homeworkQueryService.requireHomework(submission.getHomeworkId());
        accessControl.requireClassAccess(user, homework.getClassId());

        submission.grade(request.grade(), request.comment(), user.id(), LocalDateTime.now());
        HomeworkSubmissionEntity saved = submissionMapper.save(submission);

        studentMapper.selectById(submission.getStudentId()).ifPresent(student ->
                notificationService.notify(student.getUserId(), Status.GRADE,
                        "作业已批改：" + homework.getTitle(), "成绩：" + request.grade()));
        return HomeworkDtos.SubmissionResponse.from(saved);
    }

    private void notifyClassStudents(Long classId, String title, String content) {
        studentMapper.findActiveByClass(classId, Status.ACTIVE).forEach(student ->
                notificationService.notify(student.getUserId(), Status.HOMEWORK, title, content));
    }
}
