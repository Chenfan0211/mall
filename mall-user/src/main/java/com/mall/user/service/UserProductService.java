package com.mall.user.service;

import com.mall.api.product.dto.CategoryDTO;
import com.mall.api.user.dto.UserCommentDTO;
import com.mall.api.user.dto.UserProductCardDTO;
import com.mall.api.user.dto.UserProductDetailDTO;
import com.mall.api.user.dto.UserProductPurchaseRecordDTO;
import com.mall.api.user.dto.UserProductReviewStatsDTO;
import com.mall.api.user.vo.UserArrivalNoticeVO;
import com.mall.api.user.vo.UserCommentSubmitVO;
import com.mall.api.user.vo.UserFavoriteVO;
import com.mall.api.user.vo.UserProductQueryVO;
import com.mall.common.page.PageResult;
import java.util.List;

public interface UserProductService {

    List<String> hotKeywords(Long userId, UserProductQueryVO query);

    PageResult<CategoryDTO> pageCategories(Long userId, UserProductQueryVO query);

    PageResult<UserProductCardDTO> pageProducts(Long userId, UserProductQueryVO query);

    PageResult<UserProductCardDTO> pageActivityProducts(String activityCode, Long userId, UserProductQueryVO query);

    UserProductDetailDTO getProductDetail(Long id, Long userId, UserProductQueryVO query);

    UserProductReviewStatsDTO getReviewStats(Long id, Long userId, UserProductQueryVO query);

    PageResult<UserCommentDTO> pageComments(Long userId, UserProductQueryVO query);

    UserCommentDTO submitComment(Long userId, UserCommentSubmitVO request);

    PageResult<UserProductPurchaseRecordDTO> pagePurchaseRecords(Long id, Long userId, UserProductQueryVO query);

    PageResult<UserProductCardDTO> pageFavorites(Long userId, UserProductQueryVO query);

    Boolean favoriteProduct(Long userId, UserFavoriteVO request);

    Boolean deleteFavorite(Long productId, Long userId, UserProductQueryVO query);

    PageResult<UserProductCardDTO> pageBrowseHistory(Long userId, UserProductQueryVO query);

    Boolean clearBrowseHistory(Long userId, UserProductQueryVO query);

    Boolean deleteBrowseHistory(Long productId, Long userId, UserProductQueryVO query);

    PageResult<UserProductCardDTO> pageArrivalNotices(Long userId, UserProductQueryVO query);

    Boolean subscribeArrivalNotice(Long productId, Long userId, UserArrivalNoticeVO request);

    Boolean deleteArrivalNotice(Long noticeId, Long userId, UserProductQueryVO query);
}
