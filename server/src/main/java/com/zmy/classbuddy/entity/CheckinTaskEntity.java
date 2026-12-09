package com.zmy.classbuddy.entity;

import com.zmy.classbuddy.common.Status;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

public class CheckinTaskEntity {

    private Long id;

    private Long classId;

    private Long creatorId;

    private String title;

    private String taskType;

    private String requirement;

    private String submitType;

    private String cycle;

    private String status;

    /** 教材音频 ID（P1） */
    private Long textbookAudioId;

    /** 听读背技能 LISTEN/READ/RECITE（P1） */
    private String skill;

    /** 页码范围，如 P51-57（P1） */
    private String pageRef;

    private LocalDateTime createdAt;

    public CheckinTaskEntity() {
    }

    /**
     * 创建打卡任务并填充默认值与初始状态。
     *
     * @param classId     班级 ID
     * @param creatorId   创建人 ID
     * @param title       任务标题
     * @param taskType    任务类型，为空时默认 reading
     * @param requirement 任务要求
     * @param submitType  提交形式，为空时默认 audio
     * @param cycle       周期，为空时默认 DAILY，统一大写
     * @return 待保存的任务实体
     */
    public static CheckinTaskEntity create(Long classId, Long creatorId, String title, String taskType,
                                           String requirement, String submitType, String cycle) {
        CheckinTaskEntity task = new CheckinTaskEntity();
        task.classId = classId;
        task.creatorId = creatorId;
        task.title = title;
        task.taskType = StringUtils.hasText(taskType) ? taskType : "reading";
        task.requirement = requirement;
        task.submitType = StringUtils.hasText(submitType) ? submitType : "audio";
        task.cycle = StringUtils.hasText(cycle) ? cycle.toUpperCase() : "DAILY";
        task.status = Status.ACTIVE;
        task.createdAt = LocalDateTime.now();
        return task;
    }

    /** 任务是否处于可打卡的启用状态。 */
    public boolean isActive() {
        return Status.ACTIVE.equals(status);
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

    public String getTaskType() {
        return taskType;
    }

    public void setTaskType(String taskType) {
        this.taskType = taskType;
    }

    public String getRequirement() {
        return requirement;
    }

    public void setRequirement(String requirement) {
        this.requirement = requirement;
    }

    public String getSubmitType() {
        return submitType;
    }

    public void setSubmitType(String submitType) {
        this.submitType = submitType;
    }

    public String getCycle() {
        return cycle;
    }

    public void setCycle(String cycle) {
        this.cycle = cycle;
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
    public String getPageRef() { return pageRef; }
    public void setPageRef(String pageRef) { this.pageRef = pageRef; }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
