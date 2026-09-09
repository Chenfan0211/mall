package com.mall.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.page.PageResult;
import com.mall.product.dto.RankTagDTO;
import com.mall.product.entity.PrdRankTag;
import com.mall.product.mapper.PrdRankTagMapper;
import com.mall.product.service.RankTagService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class RankTagServiceImpl implements RankTagService {
    private final PrdRankTagMapper rankTagMapper;

    public RankTagServiceImpl(final PrdRankTagMapper rankTagMapper) { this.rankTagMapper = rankTagMapper; }

    @Override
    public PageResult<RankTagDTO> pageRankTags(final long pageNum, final long pageSize, final String keyword,
                                               final Long categoryId, final Long status) {
        final LambdaQueryWrapper<PrdRankTag> wrapper = new LambdaQueryWrapper<PrdRankTag>()
                .eq(categoryId != null, PrdRankTag::getCategoryId, categoryId)
                .eq(status != null, PrdRankTag::getStatus, status)
                .and(StringUtils.hasText(keyword), q -> q.like(PrdRankTag::getTagCode, keyword)
                        .or().like(PrdRankTag::getTagName, keyword))
                .orderByAsc(PrdRankTag::getSortNo).orderByDesc(PrdRankTag::getId);
        final Page<PrdRankTag> page = rankTagMapper.selectPage(Page.of(Math.max(1, pageNum), Math.min(200, Math.max(1, pageSize))), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(row -> new RankTagDTO(row.getId(),
                row.getTagCode(), row.getTagName(), row.getCategoryId(), row.getSortNo(), row.getStatus(),
                row.getCreateTime(), row.getUpdateTime())).toList());
    }
}
