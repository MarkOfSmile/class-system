package com.zmy.classbuddy.entity;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.common.Status;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

public class HomeworkEntity {

    private Long id;

    private Long classId;

    private Long creatorId;

    private String title;

    private String subject;

    private String content;

    private LocalDateTime deadlineAt;

    private String submitType;

    private String status;

    /** 发布作业选的教材音频 ID（P1） */
    private Long textbookAudioId;

    /** 任务技能 LISTEN/SPEAK/READ/WRITE/RECITE（P1） */
    private String skill;

    private String reviewComment;

    private Long reviewedBy;

    private LocalDateTime reviewedAt;

    private LocalDateTime createdAt;

    public HomeworkEntity() {
    }

    /**
     * 创建作业，并根据发布人身份决定初始状态。
     *
     * @param classId         班级 ID
     * @param creatorId       创建人 ID
     * @param title           作业标题
     * @param subject         科目
     * @param content         作业内容
     * @param deadlineAt      截止时间
     * @param submitType      提交形式
     * @param requiresApproval 是否需要老师审批
     * @return 待保存的作业实体
     */
    public static HomeworkEntity create(Long classId, Long creatorId, String title, String subject,
                                        String content, LocalDateTime deadlineAt, String submitType,
                                        boolean requiresApproval) {
        HomeworkEntity homework = new HomeworkEntity();
        homework.classId = classId;
        homework.creatorId = creatorId;
        homework.title = title;
        homework.subject = subject;
        homework.content = content;
        homework.deadlineAt = deadlineAt;
        homework.submitType = submitType;
        homework.status = requiresApproval ? Status.PENDING_APPROVAL : Status.PUBLISHED;
        return homework;
    }

    /**
     * 审批作业。只有待审批状态可以流转，避免重复审批。
     *
     * @param approve    是否通过
     * @param reviewerId 审批人 ID
     * @param comment    审批意见
     * @param reviewedAt 审批时间
     */
    public void review(boolean approve, Long reviewerId, String comment, LocalDateTime reviewedAt) {
        if (!Status.PENDING_APPROVAL.equals(status)) {
            throw new ApiException(HttpStatus.CONFLICT, "只有待审批作业可以审批");
        }
        this.status = approve ? Status.PUBLISHED : Status.REJECTED;
        this.reviewComment = comment;
        this.reviewedBy = reviewerId;
        this.reviewedAt = reviewedAt;
    }

    /**
     * 校验当前作业是否允许学生提交。
     *
     * @param now 当前时间
     */
    public void checkSubmittable(LocalDateTime now) {
        if (!Status.PUBLISHED.equals(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "作业当前不可提交");
        }
        if (deadlineAt != null && now.isAfter(deadlineAt)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "作业已截止，无法提交");
        }
    }

    /**
     * 判断作业是否对学生可见。
     *
     * @return 已发布或已关闭时可见
     */
    public boolean isVisibleToStudent() {
        return Status.PUBLISHED.equals(status) || Status.CLOSED.equals(status);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }

    public Long getCreatorId() {
        return creatorId;
    }

    public void setCreatorId(Long creatorId) {
        this.creatorId = creatorId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public LocalDateTime getDeadlineAt() {
        return deadlineAt;
    }

    public void setDeadlineAt(LocalDateTime deadlineAt) {
        this.deadlineAt = deadlineAt;
    }

    public String getSubmitType() {
        return submitType;
    }

    public void setSubmitType(String submitType) {
        this.submitType = submitType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getTextbookAudioId() { return textbookAudioId; }
    public void setTextbookAudioId(Long textbookAudioId) { this.textbookAudioId = textbookAudioId; }
    public String getSkill() { return skill; }
    public void setSkill(String skill) { this.skill = skill; }

    public String getReviewComment() {
        return reviewComment;
    }

    public void setReviewComment(String reviewComment) {
        this.reviewComment = reviewComment;
    }

    public Long getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(Long reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
