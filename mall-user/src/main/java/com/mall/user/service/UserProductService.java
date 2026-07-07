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

    List<String> hotKeywords(UserProductQueryVO query);

    PageResult<CategoryDTO> pageCategories(UserProductQueryVO query);

    PageResult<UserProductCardDTO> pageProducts(UserProductQueryVO query);

    PageResult<UserProductCardDTO> pageActivityProducts(String activityCode, UserProductQueryVO query);

    UserProductDetailDTO getProductDetail(Long id, UserProductQueryVO query);

    UserProductReviewStatsDTO getReviewStats(Long id, UserProductQueryVO query);

    PageResult<UserCommentDTO> pageComments(UserProductQueryVO query);

    UserCommentDTO submitComment(UserCommentSubmitVO request);

    PageResult<UserProductPurchaseRecordDTO> pagePurchaseRecords(Long id, UserProductQueryVO query);

    PageResult<UserProductCardDTO> pageFavorites(UserProductQueryVO query);

    Boolean favoriteProduct(UserFavoriteVO request);

    Boolean deleteFavorite(Long productId, UserProductQueryVO query);

    PageResult<UserProductCardDTO> pageBrowseHistory(UserProductQueryVO query);

    Boolean clearBrowseHistory(UserProductQueryVO query);

    Boolean deleteBrowseHistory(Long productId, UserProductQueryVO query);

    PageResult<UserProductCardDTO> pageArrivalNotices(UserProductQueryVO query);

    Boolean subscribeArrivalNotice(Long productId, UserArrivalNoticeVO request);

    Boolean deleteArrivalNotice(Long noticeId, UserProductQueryVO query);
}
