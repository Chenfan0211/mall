package com.mall.user.dto;

import java.time.LocalDateTime;

public record AdminUserDTO(Long id, String userNo, String nickname, String avatarUrl, String mobile,
                           Long defaultCityId, Long defaultStationId, Long riskLevel, Long status,
                           Long memberLevel, LocalDateTime createTime) {
}
