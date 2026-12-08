package com.zmy.classbuddy.entity;

import com.zmy.classbuddy.common.Status;

import java.time.LocalDateTime;

public class HomeworkSubmissionEntity {

    private Long id;

    private Long homeworkId;

    private Long studentId;

    private String content;

    /** 原始 JSON 文本，对应 MySQL JSON 列 */
    private String imageUrls;

    private String status;

    private String grade;

    private String comment;

    private Long gradedBy;

    private LocalDateTime submittedAt;

    private LocalDateTime gradedAt;

    public HomeworkSubmissionEntity() {
    }

    /**
     * 提交或重新提交作业，重置上一轮批改结果。
     *
     * @param content   文字内容
     * @param imageUrls 图片 URL 的 JSON 文本
     * @param now       提交时间
     */
    public void submit(String content, String imageUrls, LocalDateTime now) {
        this.content = content;
        this.imageUrls = imageUrls;
        this.status = Status.SUBMITTED;
        this.submittedAt = now;
        this.grade = null;
        this.comment = null;
        this.gradedBy = null;
        this.gradedAt = null;
    }

    /**
     * 批改作业并记录批改人。
     *
     * @param grade    等级
     * @param comment  评语
     * @param gradedBy 批改人 ID
     * @param now      批改时间
     */
    public void grade(String grade, String comment, Long gradedBy, LocalDateTime now) {
        this.grade = grade;
        this.comment = comment;
        this.gradedBy = gradedBy;
        this.gradedAt = now;
        this.status = Status.GRADED;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getHomeworkId() {
        return homeworkId;
    }

    public void setHomeworkId(Long homeworkId) {
        this.homeworkId = homeworkId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getImageUrls() {
        return imageUrls;
    }

    public void setImageUrls(String imageUrls) {
        this.imageUrls = imageUrls;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public Long getGradedBy() {
        return gradedBy;
    }

    public void setGradedBy(Long gradedBy) {
        this.gradedBy = gradedBy;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public LocalDateTime getGradedAt() {
        return gradedAt;
    }

    public void setGradedAt(LocalDateTime gradedAt) {
        this.gradedAt = gradedAt;
    }
}
