package com.mall.content.service;
import com.mall.common.page.PageResult; import com.mall.content.dto.ActivityDTO; import java.time.LocalDate;
public interface ActivityService { PageResult<ActivityDTO> page(long pageNum,long pageSize,String keyword,Long type,Long status,LocalDate startDate,LocalDate endDate); ActivityDTO get(Long id); }
