package com.zmy.classbuddy.entity;

import com.zmy.classbuddy.common.Status;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class CheckinRecordEntity {

    private Long id;

    private Long taskId;

    private Long studentId;

    private LocalDate checkinDate;

    private String audioUrl;

    /** 原始 JSON 文本，对应 MySQL JSON 列 */
    private String imageUrls;

    private String note;

    private Long parentRecordId;

    private Integer round;

    private String status;

    /** 只读联表字段：学生姓名，来自 students + users 的 join，不参与写入 */
    private String studentName;

    /** 转写文本：一期人工录入，二期 ASR 回填（P1） */
    private String transcript;

    /** 录音时长秒数（P1） */
    private Integer durationSec;

    /** MANUAL/PENDING/DONE（P1） */
    private String recognizeStatus;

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

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getTranscript() { return transcript; }
    public void setTranscript(String transcript) { this.transcript = transcript; }
    public Integer getDurationSec() { return durationSec; }
    public void setDurationSec(Integer durationSec) { this.durationSec = durationSec; }
    public String getRecognizeStatus() { return recognizeStatus; }
    public void setRecognizeStatus(String recognizeStatus) { this.recognizeStatus = recognizeStatus; }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
