package com.mall.user.controller;

import com.mall.api.user.dto.UserProductCardDTO;
import com.mall.api.user.vo.UserFavoriteVO;
import com.mall.api.user.vo.UserProductQueryVO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.common.security.CurrentUser;
import com.mall.user.service.UserProductService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/user")
public class UserProductActionController {

    private final UserProductService userProductService;

    public UserProductActionController(final UserProductService userProductService) {
        this.userProductService = userProductService;
    }

    @GetMapping("/favorites")
    public Result<PageResult<UserProductCardDTO>> pageFavorites(@Valid final UserProductQueryVO query) {
        return Result.success(userProductService.pageFavorites(CurrentUser.requireId(), query));
    }

    @PostMapping("/favorites")
    public Result<Boolean> favoriteProduct(@Valid @RequestBody final UserFavoriteVO request) {
        return Result.success(userProductService.favoriteProduct(CurrentUser.requireId(), request));
    }

    @DeleteMapping("/favorites/{productId}")
    public Result<Boolean> deleteFavorite(
            @PathVariable final Long productId,
            @Valid final UserProductQueryVO query) {
        return Result.success(userProductService.deleteFavorite(productId, CurrentUser.requireId(), query));
    }

    @GetMapping("/browse-history")
    public Result<PageResult<UserProductCardDTO>> pageBrowseHistory(@Valid final UserProductQueryVO query) {
        return Result.success(userProductService.pageBrowseHistory(CurrentUser.requireId(), query));
    }

    @DeleteMapping("/browse-history")
    public Result<Boolean> clearBrowseHistory(@Valid final UserProductQueryVO query) {
        return Result.success(userProductService.clearBrowseHistory(CurrentUser.requireId(), query));
    }

    @DeleteMapping("/browse-history/{productId}")
    public Result<Boolean> deleteBrowseHistory(
            @PathVariable final Long productId,
            @Valid final UserProductQueryVO query) {
        return Result.success(userProductService.deleteBrowseHistory(productId, CurrentUser.requireId(), query));
    }

    @GetMapping("/product-notices")
    public Result<PageResult<UserProductCardDTO>> pageArrivalNotices(@Valid final UserProductQueryVO query) {
        return Result.success(userProductService.pageArrivalNotices(CurrentUser.requireId(), query));
    }

    @DeleteMapping("/product-notices/{noticeId}")
    public Result<Boolean> deleteArrivalNotice(
            @PathVariable final Long noticeId,
            @Valid final UserProductQueryVO query) {
        return Result.success(userProductService.deleteArrivalNotice(noticeId, CurrentUser.requireId(), query));
    }
}
