package com.zmy.classbuddy.entity;

import com.zmy.classbuddy.common.Status;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "checkin_records")
public class CheckinRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_id", nullable = false)
    private Long taskId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "checkin_date", nullable = false)
    private LocalDate checkinDate;

    @Column(name = "audio_url", length = 512)
    private String audioUrl;

    /** 原始 JSON 文本，对应 MySQL JSON 列 */
    @Column(name = "image_urls", columnDefinition = "json")
    private String imageUrls;

    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

    @Column(name = "parent_record_id")
    private Long parentRecordId;

    @Column(name = "`round`", nullable = false)
    private Integer round;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "DATETIME(3)")
    private LocalDateTime createdAt;

    public CheckinRecordEntity() {
    }

    /**
     * 创建某轮打卡记录（尚未提交内容）。
     *
     * @param taskId         任务 ID
     * @param studentId      学生 ID
     * @param checkinDate    打卡日期
     * @param parentRecordId 被重录的父记录 ID，首次打卡为 null
     * @param round          轮次
     * @return 待保存的记录实体
     */
    public static CheckinRecordEntity create(Long taskId, Long studentId, LocalDate checkinDate,
                                             Long parentRecordId, int round) {
        CheckinRecordEntity record = new CheckinRecordEntity();
        record.taskId = taskId;
        record.studentId = studentId;
        record.checkinDate = checkinDate;
        record.parentRecordId = parentRecordId;
        record.round = round;
        return record;
    }

    /**
     * 首次提交打卡内容，状态置为 submitted。
     *
     * @param audioUrl  语音地址
     * @param imageUrls 图片 URL 的 JSON 文本
     * @param note      备注
     * @param now       提交时间
     */
    public void submit(String audioUrl, String imageUrls, String note, LocalDateTime now) {
        applySubmission(audioUrl, imageUrls, note, now);
    }

    /**
     * 重录轮次提交新的打卡内容，状态置为 submitted。
     * 轮次与父记录关系在建记录时已确定，这里只更新内容。
     *
     * @param audioUrl  语音地址
     * @param imageUrls 图片 URL 的 JSON 文本
     * @param note      备注
     * @param now       提交时间
     */
    public void correct(String audioUrl, String imageUrls, String note, LocalDateTime now) {
        applySubmission(audioUrl, imageUrls, note, now);
    }

    /** 被新一轮重录取代，状态置为 superseded。 */
    public void supersede() {
        this.status = Status.SUPERSEDED;
    }

    private void applySubmission(String audioUrl, String imageUrls, String note, LocalDateTime now) {
        this.audioUrl = audioUrl;
        this.imageUrls = imageUrls;
        this.note = note;
        this.status = Status.SUBMITTED;
        this.createdAt = now;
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

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public LocalDate getCheckinDate() {
        return checkinDate;
    }

    public void setCheckinDate(LocalDate checkinDate) {
        this.checkinDate = checkinDate;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public String getImageUrls() {
        return imageUrls;
    }

    public void setImageUrls(String imageUrls) {
        this.imageUrls = imageUrls;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Long getParentRecordId() {
        return parentRecordId;
    }

    public void setParentRecordId(Long parentRecordId) {
        this.parentRecordId = parentRecordId;
    }

    public Integer getRound() {
        return round;
    }

    public void setRound(Integer round) {
        this.round = round;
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
