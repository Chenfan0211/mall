package com.mall.job.service;

import com.mall.common.page.PageResult;
import com.mall.job.dto.JobTaskDTO;

public interface JobTaskQueryService {
    PageResult<JobTaskDTO> pageTasks(long pageNum, long pageSize, String keyword, String taskCode, Long status);
}
