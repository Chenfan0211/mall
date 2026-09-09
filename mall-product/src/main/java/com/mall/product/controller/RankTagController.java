package com.mall.product.controller;

import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.product.dto.RankTagDTO;
import com.mall.product.service.RankTagService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/product/rank-tags")
public class RankTagController {
    private final RankTagService rankTagService;

    public RankTagController(final RankTagService rankTagService) { this.rankTagService = rankTagService; }

    @GetMapping
    @PreAuthorize("hasAuthority('product:rank-tag:view')")
    public Result<PageResult<RankTagDTO>> pageRankTags(
            @RequestParam(defaultValue = "1") @Min(1) final long pageNum,
            @RequestParam(defaultValue = "20") @Min(1) @Max(200) final long pageSize,
            @RequestParam(required = false) final String keyword,
            @RequestParam(required = false) final Long categoryId,
            @RequestParam(required = false) final Long status) {
        return Result.success(rankTagService.pageRankTags(pageNum, pageSize, keyword, categoryId, status));
    }
}
