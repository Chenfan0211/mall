package com.mall.system.dto;

import java.time.LocalDateTime;

public record SystemConfigDTO(Long id, String configCode, String configName, String configValue,
                              Long configScopeType, Long configScopeId, Long versionNo, Long status,
                              LocalDateTime createTime, LocalDateTime updateTime) {
}
