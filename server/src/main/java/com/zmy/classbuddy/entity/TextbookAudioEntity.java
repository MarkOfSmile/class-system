package com.zmy.classbuddy.entity;

import com.zmy.classbuddy.common.Status;

import java.time.LocalDateTime;

/**
 * 教材配套音频：一段音频带一个技能类型。
 * 同一段 Let's talk 可以建 READ 与 RECITE 两条音频记录，分别用于朗读和背诵。
 */
public class TextbookAudioEntity {

    private Long id;
    private Long unitId;
    private String title;
    private String audioUrl;
    private Integer durationSec;
    private String skill;
    private String pageRef;
    private String transcript;
    private Integer sortNo;
    private String status;
    private LocalDateTime createdAt;

    public TextbookAudioEntity() {
    }

    public static TextbookAudioEntity create(Long unitId, String title, String audioUrl,
                                             String skill, String pageRef, String transcript,
                                             Integer durationSec, Integer sortNo) {
        TextbookAudioEntity entity = new TextbookAudioEntity();
        entity.unitId = unitId;
        entity.title = title;
        entity.audioUrl = audioUrl;
        entity.skill = normalizeSkill(skill);
        entity.pageRef = pageRef;
        entity.transcript = transcript;
        entity.durationSec = durationSec;
        entity.sortNo = sortNo == null ? 0 : sortNo;
        entity.status = Status.ACTIVE;
        entity.createdAt = LocalDateTime.now();
        return entity;
    }

    /** 技能类型统一大写，非法值回退 READ。 */
    public static String normalizeSkill(String skill) {
        if (skill == null || skill.isBlank()) return "READ";
        String upper = skill.trim().toUpperCase();
        return switch (upper) {
            case "LISTEN", "SPEAK", "READ", "WRITE", "RECITE" -> upper;
            default -> "READ";
        };
    }

    public boolean isActive() {
        return Status.ACTIVE.equals(status);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUnitId() { return unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAudioUrl() { return audioUrl; }
    public void setAudioUrl(String audioUrl) { this.audioUrl = audioUrl; }
    public Integer getDurationSec() { return durationSec; }
    public void setDurationSec(Integer durationSec) { this.durationSec = durationSec; }
    public String getSkill() { return skill; }
    public void setSkill(String skill) { this.skill = skill; }
    public String getPageRef() { return pageRef; }
    public void setPageRef(String pageRef) { this.pageRef = pageRef; }
    public String getTranscript() { return transcript; }
    public void setTranscript(String transcript) { this.transcript = transcript; }
    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
