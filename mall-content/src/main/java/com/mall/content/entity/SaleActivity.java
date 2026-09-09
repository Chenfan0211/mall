package com.mall.content.entity;
import com.baomidou.mybatisplus.annotation.TableName; import com.mall.common.domain.BaseEntity; import java.time.LocalDateTime;
@TableName("sale_activity")
public class SaleActivity extends BaseEntity {
  private String activityNo; private String activityCode; private String activityName; private Long activityType;
  private String positionCode; private Long coverAssetId; private LocalDateTime startTime; private LocalDateTime endTime;
  private String description; private Long status;
  public String getActivityNo(){return activityNo;} public void setActivityNo(String v){activityNo=v;}
  public String getActivityCode(){return activityCode;} public void setActivityCode(String v){activityCode=v;}
  public String getActivityName(){return activityName;} public void setActivityName(String v){activityName=v;}
  public Long getActivityType(){return activityType;} public void setActivityType(Long v){activityType=v;}
  public String getPositionCode(){return positionCode;} public void setPositionCode(String v){positionCode=v;}
  public Long getCoverAssetId(){return coverAssetId;} public void setCoverAssetId(Long v){coverAssetId=v;}
  public LocalDateTime getStartTime(){return startTime;} public void setStartTime(LocalDateTime v){startTime=v;}
  public LocalDateTime getEndTime(){return endTime;} public void setEndTime(LocalDateTime v){endTime=v;}
  public String getDescription(){return description;} public void setDescription(String v){description=v;}
  public Long getStatus(){return status;} public void setStatus(Long v){status=v;}
}
