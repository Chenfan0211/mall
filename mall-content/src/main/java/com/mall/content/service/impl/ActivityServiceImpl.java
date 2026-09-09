package com.mall.content.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.exception.BusinessException; import com.mall.common.page.PageResult; import com.mall.common.result.CommonErrorCode;
import com.mall.content.dto.ActivityDTO; import com.mall.content.entity.SaleActivity; import com.mall.content.mapper.SaleActivityMapper; import com.mall.content.service.ActivityService;
import java.time.LocalDate; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import org.springframework.util.StringUtils;
@Service @Transactional(readOnly=true)
public class ActivityServiceImpl implements ActivityService {
  private final SaleActivityMapper mapper; public ActivityServiceImpl(SaleActivityMapper mapper){this.mapper=mapper;}
  public PageResult<ActivityDTO> page(long pageNum,long pageSize,String keyword,Long type,Long status,LocalDate startDate,LocalDate endDate){
    var wrapper=new LambdaQueryWrapper<SaleActivity>().eq(type!=null,SaleActivity::getActivityType,type).eq(status!=null,SaleActivity::getStatus,status)
      .ge(startDate!=null,SaleActivity::getStartTime,startDate==null?null:startDate.atStartOfDay())
      .lt(endDate!=null,SaleActivity::getEndTime,endDate==null?null:endDate.plusDays(1).atStartOfDay())
      .and(StringUtils.hasText(keyword),q->q.like(SaleActivity::getActivityNo,keyword).or().like(SaleActivity::getActivityName,keyword))
      .orderByDesc(SaleActivity::getCreateTime);
    var page=mapper.selectPage(Page.of(Math.max(1,pageNum),Math.min(200,Math.max(1,pageSize))),wrapper);
    return PageResult.of(page.getTotal(),page.getRecords().stream().map(this::dto).toList());
  }
  public ActivityDTO get(Long id){var row=mapper.selectById(id);if(row==null)throw new BusinessException(CommonErrorCode.NOT_FOUND,"活动不存在");return dto(row);}
  private ActivityDTO dto(SaleActivity r){return new ActivityDTO(r.getId(),r.getActivityNo(),r.getActivityCode(),r.getActivityName(),r.getActivityType(),r.getPositionCode(),r.getCoverAssetId(),r.getStartTime(),r.getEndTime(),r.getDescription(),r.getStatus(),r.getCreateTime(),r.getUpdateTime());}
}
