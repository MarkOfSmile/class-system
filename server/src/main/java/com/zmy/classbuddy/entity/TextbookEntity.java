package com.zmy.classbuddy.entity;

import com.zmy.classbuddy.common.Status;

import java.time.LocalDateTime;

/** 教材：名称由老师自定义，不绑定出版社。 */
public class TextbookEntity {

    private Long id;
    private String name;
    private String publisher;
    private String grade;
    private String term;
    private String status;
    private LocalDateTime createdAt;

    public TextbookEntity() {
    }

    public static TextbookEntity create(String name, String publisher, String grade, String term) {
        TextbookEntity entity = new TextbookEntity();
        entity.name = name;
        entity.publisher = publisher;
        entity.grade = grade;
        entity.term = term;
        entity.status = Status.ACTIVE;
        entity.createdAt = LocalDateTime.now();
        return entity;
    }

    public boolean isActive() {
        return Status.ACTIVE.equals(status);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public String getTerm() { return term; }
    public void setTerm(String term) { this.term = term; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
