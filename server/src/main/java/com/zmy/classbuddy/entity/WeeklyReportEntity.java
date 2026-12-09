package com.zmy.classbuddy.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 听读背周报：一周一条，周三 DRAFT、周五 FINAL。
 * 终稿锁定后提供「重新打开」，用 reopen_count/时间/人留痕。
 */
public class WeeklyReportEntity {

    public static final String DRAFT = "DRAFT";
    public static final String FINAL = "FINAL";

    private Long id;
    private Long classId;
    private LocalDate weekStart;
    private LocalDate weekEnd;
    private String title;
    private String status;
    private LocalDateTime draftAt;
    private LocalDateTime finalAt;
    private Long finalBy;
    private LocalDateTime reopenedAt;
    private Long reopenedBy;
    private Integer reopenCount;
    private String summary;
    private LocalDateTime createdAt;

    public WeeklyReportEntity() {
    }

    public static WeeklyReportEntity create(Long classId, LocalDate weekStart, String title) {
        WeeklyReportEntity entity = new WeeklyReportEntity();
        entity.classId = classId;
        entity.weekStart = weekStart;
        entity.weekEnd = weekStart.plusDays(6);
        entity.title = title;
        entity.status = DRAFT;
        entity.reopenCount = 0;
        entity.draftAt = LocalDateTime.now();
        entity.createdAt = LocalDateTime.now();
        return entity;
    }

    public boolean isFinal() {
        return FINAL.equals(status);
    }

    public boolean isDraft() {
        return !isFinal();
    }

    /** 终稿 → 初稿，记录留痕。 */
    public void reopen(Long userId) {
        this.status = DRAFT;
        this.reopenedAt = LocalDateTime.now();
        this.reopenedBy = userId;
        this.reopenCount = (this.reopenCount == null ? 0 : this.reopenCount) + 1;
    }

    /** 初稿 → 终稿，锁定。 */
    public void finalize(Long userId, String summary) {
        this.status = FINAL;
        this.finalAt = LocalDateTime.now();
        this.finalBy = userId;
        this.summary = summary;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }
    public LocalDate getWeekStart() { return weekStart; }
    public void setWeekStart(LocalDate weekStart) { this.weekStart = weekStart; }
    public LocalDate getWeekEnd() { return weekEnd; }
    public void setWeekEnd(LocalDate weekEnd) { this.weekEnd = weekEnd; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getDraftAt() { return draftAt; }
    public void setDraftAt(LocalDateTime draftAt) { this.draftAt = draftAt; }
    public LocalDateTime getFinalAt() { return finalAt; }
    public void setFinalAt(LocalDateTime finalAt) { this.finalAt = finalAt; }
    public Long getFinalBy() { return finalBy; }
    public void setFinalBy(Long finalBy) { this.finalBy = finalBy; }
    public LocalDateTime getReopenedAt() { return reopenedAt; }
    public void setReopenedAt(LocalDateTime reopenedAt) { this.reopenedAt = reopenedAt; }
    public Long getReopenedBy() { return reopenedBy; }
    public void setReopenedBy(Long reopenedBy) { this.reopenedBy = reopenedBy; }
    public Integer getReopenCount() { return reopenCount; }
    public void setReopenCount(Integer reopenCount) { this.reopenCount = reopenCount; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
