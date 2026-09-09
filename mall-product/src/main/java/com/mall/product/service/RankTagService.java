package com.mall.product.service;

import com.mall.common.page.PageResult;
import com.mall.product.dto.RankTagDTO;

public interface RankTagService {
    PageResult<RankTagDTO> pageRankTags(long pageNum, long pageSize, String keyword, Long categoryId, Long status);
}
