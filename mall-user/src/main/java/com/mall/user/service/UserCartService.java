package com.mall.user.service;

import com.mall.api.user.dto.UserCartItemDTO;
import com.mall.api.user.vo.UserCartAddVO;
import com.mall.api.user.vo.UserCartQueryVO;
import com.mall.api.user.vo.UserCartUpdateVO;
import com.mall.common.page.PageResult;

public interface UserCartService {

    PageResult<UserCartItemDTO> pageCartItems(Long userId, UserCartQueryVO query);

    UserCartItemDTO addCartItem(Long userId, UserCartAddVO request);

    UserCartItemDTO updateCartItem(Long id, Long userId, UserCartUpdateVO request);

    UserCartItemDTO removeCartItem(Long id, Long userId, UserCartUpdateVO request);
}
