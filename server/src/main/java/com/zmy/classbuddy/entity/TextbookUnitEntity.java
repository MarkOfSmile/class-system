package com.zmy.classbuddy.entity;

import com.zmy.classbuddy.common.Status;

/** 教材单元/章节，承载页码范围（P51-57）。 */
public class TextbookUnitEntity {

    private Long id;
    private Long textbookId;
    private String title;
    private String pageFrom;
    private String pageTo;
    private Integer sortNo;
    private String status;

    public TextbookUnitEntity() {
    }

    public static TextbookUnitEntity create(Long textbookId, String title, String pageFrom,
                                            String pageTo, Integer sortNo) {
        TextbookUnitEntity entity = new TextbookUnitEntity();
        entity.textbookId = textbookId;
        entity.title = title;
        entity.pageFrom = pageFrom;
        entity.pageTo = pageTo;
        entity.sortNo = sortNo == null ? 0 : sortNo;
        entity.status = Status.ACTIVE;
        return entity;
    }

    /** 展示用页码范围：P51-57 / P51 / 无标注。 */
    public String pageRange() {
        if (pageFrom == null && pageTo == null) return "";
        if (pageFrom != null && pageTo != null && !pageFrom.equals(pageTo)) {
            return pageFrom + "-" + stripP(pageTo);
        }
        return pageFrom != null ? pageFrom : pageTo;
    }

    private String stripP(String value) {
        return value != null && value.toUpperCase().startsWith("P") ? value.substring(1) : value;
    }

    public boolean isActive() {
        return Status.ACTIVE.equals(status);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTextbookId() { return textbookId; }
    public void setTextbookId(Long textbookId) { this.textbookId = textbookId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getPageFrom() { return pageFrom; }
    public void setPageFrom(String pageFrom) { this.pageFrom = pageFrom; }
    public String getPageTo() { return pageTo; }
    public void setPageTo(String pageTo) { this.pageTo = pageTo; }
    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
