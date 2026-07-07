package com.mall.user.service;

import com.mall.api.user.dto.UserAccountSecurityDTO;
import com.mall.api.user.dto.UserProfileDTO;
import com.mall.api.user.dto.UserPickupPersonDTO;
import com.mall.api.user.dto.UserStationApplyDTO;
import com.mall.api.user.vo.UserPickupPersonVO;
import com.mall.api.user.vo.UserProfileQueryVO;
import com.mall.api.user.vo.UserStationApplyVO;
import com.mall.common.page.PageResult;

public interface UserProfileService {

    PageResult<UserPickupPersonDTO> pageReceivers(UserProfileQueryVO query);

    UserPickupPersonDTO createReceiver(UserPickupPersonVO request);

    UserPickupPersonDTO updateReceiver(Long id, UserPickupPersonVO request);

    Boolean deleteReceiver(Long id, Long userId);

    Boolean setDefaultReceiver(Long id, Long userId);

    PageResult<UserStationApplyDTO> pageStationApplies(UserProfileQueryVO query);

    UserStationApplyDTO getLatestStationApply(UserProfileQueryVO query);

    UserStationApplyDTO submitStationApply(UserStationApplyVO request);

    UserAccountSecurityDTO getAccountSecuritySummary(UserProfileQueryVO query);

    UserProfileDTO getUserProfile(UserProfileQueryVO query);

    Boolean cancelAccount(UserProfileQueryVO query);
}
