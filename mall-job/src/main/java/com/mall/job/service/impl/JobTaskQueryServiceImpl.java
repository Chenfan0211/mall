package com.mall.job.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.page.PageResult;
import com.mall.job.dto.JobTaskDTO;
import com.mall.job.entity.SysTask;
import com.mall.job.mapper.SysTaskMapper;
import com.mall.job.service.JobTaskQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class JobTaskQueryServiceImpl implements JobTaskQueryService {
    private final SysTaskMapper taskMapper;

    public JobTaskQueryServiceImpl(final SysTaskMapper taskMapper) { this.taskMapper = taskMapper; }

    @Override
    public PageResult<JobTaskDTO> pageTasks(final long pageNum, final long pageSize, final String keyword,
                                             final String taskCode, final Long status) {
        final LambdaQueryWrapper<SysTask> wrapper = new LambdaQueryWrapper<SysTask>()
                .eq(StringUtils.hasText(taskCode), SysTask::getTaskCode, taskCode)
                .eq(status != null, SysTask::getStatus, status)
                .and(StringUtils.hasText(keyword), q -> q.like(SysTask::getTaskNo, keyword)
                        .or().like(SysTask::getTaskName, keyword).or().like(SysTask::getBizNo, keyword))
                .orderByDesc(SysTask::getCreateTime);
        final Page<SysTask> page = taskMapper.selectPage(Page.of(Math.max(1, pageNum), Math.min(200, Math.max(1, pageSize))), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(row -> new JobTaskDTO(
                row.getId(), row.getTaskNo(), row.getTaskCode(), row.getTaskName(), row.getBizType(), row.getBizNo(),
                row.getRetryCount(), row.getNextRetryTime(), row.getStatus(), row.getFailReason(), row.getCreateTime(),
                row.getUpdateTime())).toList());
    }
}
