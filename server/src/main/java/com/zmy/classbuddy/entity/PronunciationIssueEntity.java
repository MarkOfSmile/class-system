package com.zmy.classbuddy.entity;

import java.time.LocalDateTime;

/** 错词标注：挂在学生录音记录上，一期由老师听录音后人工录入。 */
public class PronunciationIssueEntity {

    public static final String MISREAD = "MISREAD";
    public static final String MISSING = "MISSING";
    public static final String EXTRA = "EXTRA";
    public static final String PRONUNCIATION = "PRONUNCIATION";

    private Long id;
    private Long recordId;
    private String word;
    private String issueType;
    private String suggestion;
    private Long createdBy;
    private Boolean read;
    private LocalDateTime createdAt;

    /** 只读联表字段：周报聚合时由 checkin_records.student_id 带入，不参与写入 */
    private Long studentId;

    public PronunciationIssueEntity() {
    }

    public static PronunciationIssueEntity create(Long recordId, String word, String issueType,
                                                  String suggestion, Long createdBy) {
        PronunciationIssueEntity entity = new PronunciationIssueEntity();
        entity.recordId = recordId;
        entity.word = word;
        entity.issueType = normalizeType(issueType);
        entity.suggestion = suggestion;
        entity.createdBy = createdBy;
        entity.read = false;
        entity.createdAt = LocalDateTime.now();
        return entity;
    }

    public static String normalizeType(String type) {
        if (type == null || type.isBlank()) return MISREAD;
        String upper = type.trim().toUpperCase();
        return switch (upper) {
            case MISREAD, MISSING, EXTRA, PRONUNCIATION -> upper;
            default -> MISREAD;
        };
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }
    public String getWord() { return word; }
    public void setWord(String word) { this.word = word; }
    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }
    public String getSuggestion() { return suggestion; }
    public void setSuggestion(String suggestion) { this.suggestion = suggestion; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public Boolean getRead() { return read; }
    public void setRead(Boolean read) { this.read = read; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
}
