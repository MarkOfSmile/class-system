package com.zmy.classbuddy.entity;

/** 周报明细：一个学生 × 听/读/背 三列。 */
public class WeeklyReportItemEntity {

    public static final String PASS = "✓";
    public static final String FAIL = "✗";

    private Long id;
    private Long reportId;
    private Long studentId;
    private String listenResult;
    private String readResult;
    private String reciteResult;
    private String listenNote;
    private String readNote;
    private String reciteNote;
    private Integer rankNo;
    private Boolean manual;

    public WeeklyReportItemEntity() {
    }

    public static WeeklyReportItemEntity create(Long reportId, Long studentId) {
        WeeklyReportItemEntity item = new WeeklyReportItemEntity();
        item.reportId = reportId;
        item.studentId = studentId;
        item.manual = false;
        return item;
    }

    /** 自动预填结果：不覆盖老师改判（is_manual=1）。 */
    public void autoFill(String skill, String result, String note) {
        if (Boolean.TRUE.equals(manual)) return;
        switch (skill) {
            case "LISTEN" -> { listenResult = result; listenNote = note; }
            case "READ" -> { readResult = result; readNote = note; }
            case "RECITE" -> { reciteResult = result; reciteNote = note; }
            default -> { /* WRITE 不进周报三列 */ }
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getReportId() { return reportId; }
    public void setReportId(Long reportId) { this.reportId = reportId; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getListenResult() { return listenResult; }
    public void setListenResult(String listenResult) { this.listenResult = listenResult; }
    public String getReadResult() { return readResult; }
    public void setReadResult(String readResult) { this.readResult = readResult; }
    public String getReciteResult() { return reciteResult; }
    public void setReciteResult(String reciteResult) { this.reciteResult = reciteResult; }
    public String getListenNote() { return listenNote; }
    public void setListenNote(String listenNote) { this.listenNote = listenNote; }
    public String getReadNote() { return readNote; }
    public void setReadNote(String readNote) { this.readNote = readNote; }
    public String getReciteNote() { return reciteNote; }
    public void setReciteNote(String reciteNote) { this.reciteNote = reciteNote; }
    public Integer getRankNo() { return rankNo; }
    public void setRankNo(Integer rankNo) { this.rankNo = rankNo; }
    public Boolean getManual() { return manual; }
    public void setManual(Boolean manual) { this.manual = manual; }
}
