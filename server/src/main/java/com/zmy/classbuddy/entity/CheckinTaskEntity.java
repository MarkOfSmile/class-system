package com.zmy.classbuddy.entity;

import com.zmy.classbuddy.common.Status;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Entity
@Table(name = "checkin_tasks")
public class CheckinTaskEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "class_id", nullable = false)
    private Long classId;

    @Column(name = "creator_id", nullable = false)
    private Long creatorId;

    @Column(name = "title", length = 200, nullable = false)
    private String title;

    @Column(name = "task_type", length = 32, nullable = false)
    private String taskType;

    @Column(name = "requirement", columnDefinition = "TEXT")
    private String requirement;

    @Column(name = "submit_type", length = 32, nullable = false)
    private String submitType;

    @Column(name = "cycle", length = 32, nullable = false)
    private String cycle;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "DATETIME(3)")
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

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
