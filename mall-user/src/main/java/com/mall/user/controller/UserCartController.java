package com.mall.user.controller;

import com.mall.api.user.dto.UserCartItemDTO;
import com.mall.api.user.vo.UserCartAddVO;
import com.mall.api.user.vo.UserCartQueryVO;
import com.mall.api.user.vo.UserCartUpdateVO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.common.security.CurrentUser;
import com.mall.user.service.UserCartService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/user/cart")
public class UserCartController {

    private final UserCartService userCartService;

    public UserCartController(final UserCartService userCartService) {
        this.userCartService = userCartService;
    }

    @GetMapping("/items")
    public Result<PageResult<UserCartItemDTO>> pageCartItems(@Valid final UserCartQueryVO query) {
        return Result.success(userCartService.pageCartItems(CurrentUser.requireId(), query));
    }

    @PostMapping("/items")
    public Result<UserCartItemDTO> addCartItem(@Valid @RequestBody final UserCartAddVO request) {
        return Result.success(userCartService.addCartItem(CurrentUser.requireId(), request));
    }

    @PutMapping("/items/{id}")
    public Result<UserCartItemDTO> updateCartItem(
            @PathVariable final Long id,
            @Valid @RequestBody final UserCartUpdateVO request) {
        return Result.success(userCartService.updateCartItem(id, CurrentUser.requireId(), request));
    }

    @DeleteMapping("/items/{id}")
    public Result<UserCartItemDTO> removeCartItem(
            @PathVariable final Long id,
            @Valid @RequestBody final UserCartUpdateVO request) {
        return Result.success(userCartService.removeCartItem(id, CurrentUser.requireId(), request));
    }
}
