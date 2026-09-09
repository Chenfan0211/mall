package com.mall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.page.PageResult;
import com.mall.user.dto.AdminUserDTO;
import com.mall.user.entity.UsrUser;
import com.mall.user.mapper.UsrUserMapper;
import com.mall.user.service.AdminUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class AdminUserServiceImpl implements AdminUserService {
    private final UsrUserMapper userMapper;

    public AdminUserServiceImpl(final UsrUserMapper userMapper) { this.userMapper = userMapper; }

    @Override
    public PageResult<AdminUserDTO> pageUsers(final long pageNum, final long pageSize, final String keyword,
                                               final Long cityId, final Long stationId, final Long riskLevel,
                                               final Long status) {
        final LambdaQueryWrapper<UsrUser> wrapper = new LambdaQueryWrapper<UsrUser>()
                .eq(cityId != null, UsrUser::getDefaultCityId, cityId)
                .eq(stationId != null, UsrUser::getDefaultStationId, stationId)
                .eq(riskLevel != null, UsrUser::getRiskLevel, riskLevel)
                .eq(status != null, UsrUser::getStatus, status)
                .and(StringUtils.hasText(keyword), q -> q.like(UsrUser::getUserNo, keyword)
                        .or().like(UsrUser::getNickname, keyword).or().like(UsrUser::getMobile, keyword))
                .orderByDesc(UsrUser::getCreateTime);
        final Page<UsrUser> page = userMapper.selectPage(Page.of(Math.max(1, pageNum), Math.min(200, Math.max(1, pageSize))), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(row -> new AdminUserDTO(row.getId(),
                row.getUserNo(), row.getNickname(), row.getAvatarUrl(), maskMobile(row.getMobile()),
                row.getDefaultCityId(), row.getDefaultStationId(), row.getRiskLevel(), row.getStatus(),
                row.getMemberLevel(), row.getCreateTime())).toList());
    }

    private String maskMobile(final String mobile) {
        if (!StringUtils.hasText(mobile) || mobile.length() < 7) return mobile;
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }
}
