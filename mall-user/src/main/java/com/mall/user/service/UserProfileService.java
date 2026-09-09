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

    PageResult<UserPickupPersonDTO> pageReceivers(Long userId, UserProfileQueryVO query);

    UserPickupPersonDTO createReceiver(Long userId, UserPickupPersonVO request);

    UserPickupPersonDTO updateReceiver(Long id, Long userId, UserPickupPersonVO request);

    Boolean deleteReceiver(Long id, Long userId);

    Boolean setDefaultReceiver(Long id, Long userId);

    PageResult<UserStationApplyDTO> pageStationApplies(Long userId, UserProfileQueryVO query);

    UserStationApplyDTO getLatestStationApply(Long userId, UserProfileQueryVO query);

    UserStationApplyDTO submitStationApply(Long userId, UserStationApplyVO request);

    UserAccountSecurityDTO getAccountSecuritySummary(Long userId, UserProfileQueryVO query);

    UserProfileDTO getUserProfile(Long userId, UserProfileQueryVO query);

    Boolean cancelAccount(Long userId, UserProfileQueryVO query);
}
