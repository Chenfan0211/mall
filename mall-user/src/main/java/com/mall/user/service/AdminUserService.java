package com.mall.user.service;

import com.mall.common.page.PageResult;
import com.mall.user.dto.AdminUserDTO;

public interface AdminUserService {
    PageResult<AdminUserDTO> pageUsers(long pageNum, long pageSize, String keyword, Long cityId,
                                        Long stationId, Long riskLevel, Long status);
}
