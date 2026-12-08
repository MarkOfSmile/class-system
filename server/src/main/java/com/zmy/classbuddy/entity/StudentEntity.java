package com.zmy.classbuddy.entity;

public class StudentEntity {

    private Long id;

    private Long userId;

    private Long classId;

    private String studentNo;

    /** 原始 JSON 文本，对应 MySQL JSON 列 */
    private String parentOpenids;

    private String status;

    public StudentEntity() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getParentOpenids() {
        return parentOpenids;
    }

    public void setParentOpenids(String parentOpenids) {
        this.parentOpenids = parentOpenids;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
