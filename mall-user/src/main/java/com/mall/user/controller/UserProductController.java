package com.mall.user.controller;

import com.mall.api.product.dto.CategoryDTO;
import com.mall.api.user.dto.UserCommentDTO;
import com.mall.api.user.dto.UserProductCardDTO;
import com.mall.api.user.dto.UserProductDetailDTO;
import com.mall.api.user.dto.UserProductPurchaseRecordDTO;
import com.mall.api.user.dto.UserProductReviewStatsDTO;
import com.mall.api.user.vo.UserArrivalNoticeVO;
import com.mall.api.user.vo.UserCommentSubmitVO;
import com.mall.api.user.vo.UserProductQueryVO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.common.security.CurrentUser;
import com.mall.user.service.UserProductService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/user/products")
public class UserProductController {

    private final UserProductService userProductService;

    public UserProductController(final UserProductService userProductService) {
        this.userProductService = userProductService;
    }

    @GetMapping("/categories")
    public Result<PageResult<CategoryDTO>> pageCategories(@Valid final UserProductQueryVO query) {
        return Result.success(userProductService.pageCategories(CurrentUser.idOrNull(), query));
    }

    @GetMapping("/hot-keywords")
    public Result<List<String>> hotKeywords(@Valid final UserProductQueryVO query) {
        return Result.success(userProductService.hotKeywords(CurrentUser.idOrNull(), query));
    }

    @GetMapping
    public Result<PageResult<UserProductCardDTO>> pageProducts(@Valid final UserProductQueryVO query) {
        return Result.success(userProductService.pageProducts(CurrentUser.idOrNull(), query));
    }

    @GetMapping("/{id}")
    public Result<UserProductDetailDTO> getProductDetail(
            @PathVariable final Long id,
            @Valid final UserProductQueryVO query) {
        return Result.success(userProductService.getProductDetail(id, CurrentUser.idOrNull(), query));
    }

    @GetMapping("/{id}/review-stats")
    public Result<UserProductReviewStatsDTO> getReviewStats(
            @PathVariable final Long id,
            @Valid final UserProductQueryVO query) {
        return Result.success(userProductService.getReviewStats(id, CurrentUser.idOrNull(), query));
    }

    @GetMapping("/{id}/purchase-records")
    public Result<PageResult<UserProductPurchaseRecordDTO>> pagePurchaseRecords(
            @PathVariable final Long id,
            @Valid final UserProductQueryVO query) {
        return Result.success(userProductService.pagePurchaseRecords(id, CurrentUser.idOrNull(), query));
    }

    @GetMapping("/comments")
    public Result<PageResult<UserCommentDTO>> pageComments(@Valid final UserProductQueryVO query) {
        return Result.success(userProductService.pageComments(CurrentUser.idOrNull(), query));
    }

    @PostMapping("/comments")
    public Result<UserCommentDTO> submitComment(@Valid @RequestBody final UserCommentSubmitVO request) {
        return Result.success(userProductService.submitComment(CurrentUser.requireId(), request));
    }

    @PostMapping("/{id}/arrival-notices")
    public Result<Boolean> subscribeArrivalNotice(
            @PathVariable final Long id,
            @Valid @RequestBody final UserArrivalNoticeVO request) {
        return Result.success(userProductService.subscribeArrivalNotice(id, CurrentUser.requireId(), request));
    }
}
