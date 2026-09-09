package com.mall.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

@TableName("prd_rank_tag")
public class PrdRankTag extends BaseEntity {
    private String tagCode;
    private String tagName;
    private Long categoryId;
    private Long sortNo;
    private Long status;

    public String getTagCode() { return tagCode; }
    public void setTagCode(final String tagCode) { this.tagCode = tagCode; }
    public String getTagName() { return tagName; }
    public void setTagName(final String tagName) { this.tagName = tagName; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(final Long categoryId) { this.categoryId = categoryId; }
    public Long getSortNo() { return sortNo; }
    public void setSortNo(final Long sortNo) { this.sortNo = sortNo; }
    public Long getStatus() { return status; }
    public void setStatus(final Long status) { this.status = status; }
}
