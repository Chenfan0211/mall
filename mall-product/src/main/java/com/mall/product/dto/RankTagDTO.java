package com.mall.product.dto;

import java.time.LocalDateTime;

public record RankTagDTO(Long id, String tagCode, String tagName, Long categoryId, Long sortNo, Long status,
                         LocalDateTime createTime, LocalDateTime updateTime) {
}
