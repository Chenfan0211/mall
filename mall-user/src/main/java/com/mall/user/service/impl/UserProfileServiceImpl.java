package com.mall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.api.user.dto.UserAccountSecurityDTO;
import com.mall.api.user.dto.UserProfileDTO;
import com.mall.api.user.dto.UserPickupPersonDTO;
import com.mall.api.user.dto.UserStationApplyDTO;
import com.mall.api.user.vo.UserPickupPersonVO;
import com.mall.api.user.vo.UserProfileQueryVO;
import com.mall.api.user.vo.UserStationApplyVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.user.entity.AfsAfterSale;
import com.mall.user.entity.OrdOrder;
import com.mall.user.entity.UsrPickupPerson;
import com.mall.user.entity.UsrStationApply;
import com.mall.user.entity.UsrUser;
import com.mall.user.mapper.AfsAfterSaleMapper;
import com.mall.user.mapper.OrdOrderMapper;
import com.mall.user.mapper.UsrPickupPersonMapper;
import com.mall.user.mapper.UsrStationApplyMapper;
import com.mall.user.mapper.UsrUserMapper;
import com.mall.user.service.UserProfileService;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class UserProfileServiceImpl extends UserReadSupport implements UserProfileService {

    private static final Long ENABLED = 1L;
    private static final Long DISABLED = 2L;
    private static final Long YES = 1L;
    private static final Long NO = 0L;
    private static final Long USER_CANCELLED = 3L;
    private static final Long APPLY_WAIT_AUDIT = 10L;
    private static final Long TRADE_COMPLETED = 50L;
    private static final Long TRADE_CLOSED = 30L;
    private static final Long AFTER_SALE_REFUND_SUCCESS = 40L;
    private static final Long AFTER_SALE_REJECTED = 60L;
    private static final Long AFTER_SALE_CANCELLED = 70L;
    private static final DateTimeFormatter NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final UsrPickupPersonMapper pickupPersonMapper;
    private final UsrStationApplyMapper stationApplyMapper;
    private final UsrUserMapper userMapper;
    private final OrdOrderMapper orderMapper;
    private final AfsAfterSaleMapper afterSaleMapper;

    public UserProfileServiceImpl(
            final UsrPickupPersonMapper pickupPersonMapper,
            final UsrStationApplyMapper stationApplyMapper,
            final UsrUserMapper userMapper,
            final OrdOrderMapper orderMapper,
            final AfsAfterSaleMapper afterSaleMapper) {
        this.pickupPersonMapper = pickupPersonMapper;
        this.stationApplyMapper = stationApplyMapper;
        this.userMapper = userMapper;
        this.orderMapper = orderMapper;
        this.afterSaleMapper = afterSaleMapper;
    }

    @Override
    public PageResult<UserPickupPersonDTO> pageReceivers(final UserProfileQueryVO query) {
        final UserProfileQueryVO safeQuery = validateUserQuery(query);
        final LambdaQueryWrapper<UsrPickupPerson> wrapper = new LambdaQueryWrapper<UsrPickupPerson>()
                .eq(UsrPickupPerson::getUserId, safeQuery.getUserId())
                .eq(safeQuery.getStatus() != null, UsrPickupPerson::getStatus, safeQuery.getStatus())
                .orderByDesc(UsrPickupPerson::getDefaultFlag)
                .orderByDesc(UsrPickupPerson::getId);
        return toPage(safeQuery, pickupPersonMapper, wrapper, this::toPickupPersonDTO);
    }

    @Override
    @Transactional
    public UserPickupPersonDTO createReceiver(final UserPickupPersonVO request) {
        validateReceiver(request);
        final LocalDateTime now = LocalDateTime.now();
        final boolean first = pickupPersonMapper.selectCount(new LambdaQueryWrapper<UsrPickupPerson>()
                .eq(UsrPickupPerson::getUserId, request.getUserId())
                .eq(UsrPickupPerson::getStatus, ENABLED)) == 0L;
        final Long defaultFlag = first || YES.equals(request.getDefaultFlag()) ? YES : NO;
        if (YES.equals(defaultFlag)) {
            clearDefaultReceiver(request.getUserId(), now);
        }
        final UsrPickupPerson receiver = new UsrPickupPerson();
        prepareCreate(receiver, IdWorker.getId(), now);
        receiver.setUserId(request.getUserId());
        receiver.setPickupName(request.getPickupName().trim());
        receiver.setPickupMobile(request.getPickupMobile().trim());
        receiver.setDefaultFlag(defaultFlag);
        receiver.setStatus(ENABLED);
        pickupPersonMapper.insert(receiver);
        return toPickupPersonDTO(receiver);
    }

    @Override
    @Transactional
    public UserPickupPersonDTO updateReceiver(final Long id, final UserPickupPersonVO request) {
        validateReceiver(request);
        final UsrPickupPerson receiver = loadReceiver(id, request.getUserId());
        final LocalDateTime now = LocalDateTime.now();
        if (YES.equals(request.getDefaultFlag())) {
            clearDefaultReceiver(request.getUserId(), now);
            receiver.setDefaultFlag(YES);
        }
        receiver.setPickupName(request.getPickupName().trim());
        receiver.setPickupMobile(request.getPickupMobile().trim());
        receiver.setStatus(ENABLED);
        prepareUpdate(receiver, now);
        pickupPersonMapper.updateById(receiver);
        return toPickupPersonDTO(receiver);
    }

    @Override
    @Transactional
    public Boolean deleteReceiver(final Long id, final Long userId) {
        final UsrPickupPerson receiver = loadReceiver(id, userId);
        final LocalDateTime now = LocalDateTime.now();
        final boolean wasDefault = YES.equals(receiver.getDefaultFlag());
        receiver.setStatus(DISABLED);
        receiver.setDefaultFlag(NO);
        prepareUpdate(receiver, now);
        pickupPersonMapper.updateById(receiver);
        if (wasDefault) {
            final UsrPickupPerson next = pickupPersonMapper.selectList(new LambdaQueryWrapper<UsrPickupPerson>()
                            .eq(UsrPickupPerson::getUserId, userId)
                            .eq(UsrPickupPerson::getStatus, ENABLED)
                            .orderByDesc(UsrPickupPerson::getId))
                    .stream()
                    .findFirst()
                    .orElse(null);
            if (next != null) {
                next.setDefaultFlag(YES);
                prepareUpdate(next, now);
                pickupPersonMapper.updateById(next);
            }
        }
        return true;
    }

    @Override
    @Transactional
    public Boolean setDefaultReceiver(final Long id, final Long userId) {
        final UsrPickupPerson receiver = loadReceiver(id, userId);
        final LocalDateTime now = LocalDateTime.now();
        clearDefaultReceiver(userId, now);
        receiver.setDefaultFlag(YES);
        prepareUpdate(receiver, now);
        pickupPersonMapper.updateById(receiver);
        return true;
    }

    @Override
    public PageResult<UserStationApplyDTO> pageStationApplies(final UserProfileQueryVO query) {
        final UserProfileQueryVO safeQuery = validateUserQuery(query);
        final LambdaQueryWrapper<UsrStationApply> wrapper = new LambdaQueryWrapper<UsrStationApply>()
                .eq(UsrStationApply::getUserId, safeQuery.getUserId())
                .eq(safeQuery.getCityId() != null, UsrStationApply::getCityId, safeQuery.getCityId())
                .eq(safeQuery.getStationId() != null, UsrStationApply::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getStatus() != null, UsrStationApply::getStatus, safeQuery.getStatus())
                .orderByDesc(UsrStationApply::getId);
        return toPage(safeQuery, stationApplyMapper, wrapper, this::toStationApplyDTO);
    }

    @Override
    public UserStationApplyDTO getLatestStationApply(final UserProfileQueryVO query) {
        final UserProfileQueryVO safeQuery = validateUserQuery(query);
        final UsrStationApply entity = stationApplyMapper.selectList(new LambdaQueryWrapper<UsrStationApply>()
                        .eq(UsrStationApply::getUserId, safeQuery.getUserId())
                        .eq(safeQuery.getCityId() != null, UsrStationApply::getCityId, safeQuery.getCityId())
                        .orderByDesc(UsrStationApply::getId))
                .stream()
                .findFirst()
                .orElse(null);
        return entity == null ? null : toStationApplyDTO(entity);
    }

    @Override
    @Transactional
    public UserStationApplyDTO submitStationApply(final UserStationApplyVO request) {
        validateStationApply(request);
        final LocalDateTime now = LocalDateTime.now();
        final UsrStationApply entity = new UsrStationApply();
        prepareCreate(entity, IdWorker.getId(), now);
        entity.setApplyNo("AP" + now.format(NO_TIME_FORMATTER));
        entity.setUserId(request.getUserId());
        entity.setCityId(request.getCityId());
        entity.setStationId(request.getStationId());
        entity.setApplyType(request.getApplyType());
        entity.setContactName(request.getContactName().trim());
        entity.setContactMobile(request.getContactMobile().trim());
        entity.setStoreName(request.getStoreName().trim());
        entity.setStoreAddress(request.getStoreAddress().trim());
        entity.setApplyReason(StringUtils.hasText(request.getApplyReason()) ? request.getApplyReason().trim() : null);
        entity.setStatus(APPLY_WAIT_AUDIT);
        stationApplyMapper.insert(entity);
        return toStationApplyDTO(entity);
    }

    @Override
    public UserAccountSecurityDTO getAccountSecuritySummary(final UserProfileQueryVO query) {
        final UserProfileQueryVO safeQuery = validateUserQuery(query);
        final UsrUser user = loadUser(safeQuery.getUserId());
        final long uncompletedOrders = countUncompletedOrders(safeQuery.getUserId());
        final long processingAfterSales = countProcessingAfterSales(safeQuery.getUserId());
        final UserAccountSecurityDTO dto = new UserAccountSecurityDTO();
        dto.setUserId(user.getId());
        dto.setNickname(user.getNickname());
        dto.setMobile(maskMobile(user.getMobile()));
        dto.setUncompletedOrderCount(uncompletedOrders);
        dto.setProcessingAfterSaleCount(processingAfterSales);
        dto.setCanCancel(uncompletedOrders == 0L && processingAfterSales == 0L);
        dto.setBlockReason(Boolean.TRUE.equals(dto.getCanCancel()) ? null : "存在未完成订单或处理中售后");
        return dto;
    }

    @Override
    public UserProfileDTO getUserProfile(final UserProfileQueryVO query) {
        final UserProfileQueryVO safeQuery = validateUserQuery(query);
        final UsrUser user = loadUser(safeQuery.getUserId());
        final UserProfileDTO dto = new UserProfileDTO();
        dto.setUserId(user.getId());
        dto.setNickname(user.getNickname());
        dto.setAvatarUrl(user.getAvatarUrl());
        dto.setMobile(maskMobile(user.getMobile()));
        final long level = user.getMemberLevel() == null ? 0L : user.getMemberLevel();
        dto.setMemberLevel(level);
        dto.setMemberLevelName(memberLevelName(level));
        return dto;
    }

    private String memberLevelName(final long level) {
        if (level >= 2L) {
            return "鲜选VIP";
        }
        if (level == 1L) {
            return "鲜选会员";
        }
        return "普通用户";
    }

    @Override
    @Transactional
    public Boolean cancelAccount(final UserProfileQueryVO query) {
        final UserProfileQueryVO safeQuery = validateUserQuery(query);
        final UserAccountSecurityDTO security = getAccountSecuritySummary(safeQuery);
        if (!Boolean.TRUE.equals(security.getCanCancel())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, security.getBlockReason());
        }
        final UsrUser user = loadUser(safeQuery.getUserId());
        user.setStatus(USER_CANCELLED);
        prepareUpdate(user, LocalDateTime.now());
        userMapper.updateById(user);
        return true;
    }

    private UserProfileQueryVO validateUserQuery(final UserProfileQueryVO query) {
        if (query == null || query.getUserId() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        return query;
    }

    private void validateReceiver(final UserPickupPersonVO request) {
        if (request == null || request.getUserId() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        if (!StringUtils.hasText(request.getPickupName())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "提货人姓名不能为空");
        }
        if (!StringUtils.hasText(request.getPickupMobile()) || !request.getPickupMobile().trim().matches("^1\\d{10}$")) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "提货人手机号格式不正确");
        }
    }

    private void validateStationApply(final UserStationApplyVO request) {
        if (request == null || request.getUserId() == null || request.getCityId() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID和城市ID不能为空");
        }
        if (request.getApplyType() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "申请类型不能为空");
        }
        if (!StringUtils.hasText(request.getContactName())
                || !StringUtils.hasText(request.getContactMobile())
                || !StringUtils.hasText(request.getStoreName())
                || !StringUtils.hasText(request.getStoreAddress())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "联系人、手机号、门店名称和地址不能为空");
        }
        if (!request.getContactMobile().trim().matches("^1\\d{10}$")) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "手机号格式不正确");
        }
    }

    private UsrPickupPerson loadReceiver(final Long id, final Long userId) {
        if (id == null || userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "提货人ID和用户ID不能为空");
        }
        final UsrPickupPerson receiver = pickupPersonMapper.selectById(id);
        if (receiver == null || !ENABLED.equals(receiver.getStatus())) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "提货人不存在");
        }
        if (!Objects.equals(userId, receiver.getUserId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "不能操作其他用户的提货人");
        }
        return receiver;
    }

    private UsrUser loadUser(final Long userId) {
        final UsrUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private void clearDefaultReceiver(final Long userId, final LocalDateTime now) {
        final List<UsrPickupPerson> defaults = pickupPersonMapper.selectList(new LambdaQueryWrapper<UsrPickupPerson>()
                .eq(UsrPickupPerson::getUserId, userId)
                .eq(UsrPickupPerson::getDefaultFlag, YES)
                .eq(UsrPickupPerson::getStatus, ENABLED));
        defaults.forEach(item -> {
            item.setDefaultFlag(NO);
            prepareUpdate(item, now);
            pickupPersonMapper.updateById(item);
        });
    }

    private long countUncompletedOrders(final Long userId) {
        return orderMapper.selectCount(new LambdaQueryWrapper<OrdOrder>()
                .eq(OrdOrder::getUserId, userId)
                .notIn(OrdOrder::getTradeStatus, List.of(TRADE_COMPLETED, TRADE_CLOSED)));
    }

    private long countProcessingAfterSales(final Long userId) {
        return afterSaleMapper.selectCount(new LambdaQueryWrapper<AfsAfterSale>()
                .eq(AfsAfterSale::getUserId, userId)
                .notIn(AfsAfterSale::getStatus, List.of(
                        AFTER_SALE_REFUND_SUCCESS,
                        AFTER_SALE_REJECTED,
                        AFTER_SALE_CANCELLED)));
    }

    private UserPickupPersonDTO toPickupPersonDTO(final UsrPickupPerson entity) {
        final UserPickupPersonDTO dto = new UserPickupPersonDTO();
        dto.setId(entity.getId());
        dto.setUserId(entity.getUserId());
        dto.setPickupName(entity.getPickupName());
        dto.setPickupMobile(entity.getPickupMobile());
        dto.setDefaultFlag(entity.getDefaultFlag());
        dto.setStatus(entity.getStatus());
        dto.setCreateTime(entity.getCreateTime());
        return dto;
    }

    private UserStationApplyDTO toStationApplyDTO(final UsrStationApply entity) {
        final UserStationApplyDTO dto = new UserStationApplyDTO();
        dto.setId(entity.getId());
        dto.setApplyNo(entity.getApplyNo());
        dto.setUserId(entity.getUserId());
        dto.setCityId(entity.getCityId());
        dto.setStationId(entity.getStationId());
        dto.setApplyType(entity.getApplyType());
        dto.setContactName(entity.getContactName());
        dto.setContactMobile(maskMobile(entity.getContactMobile()));
        dto.setStoreName(entity.getStoreName());
        dto.setStoreAddress(entity.getStoreAddress());
        dto.setApplyReason(entity.getApplyReason());
        dto.setStatus(entity.getStatus());
        dto.setRejectReason(entity.getRejectReason());
        dto.setAuditTime(entity.getAuditTime());
        dto.setCreateTime(entity.getCreateTime());
        return dto;
    }

    private String maskMobile(final String mobile) {
        if (!StringUtils.hasText(mobile) || mobile.length() < 11) {
            return mobile;
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(7);
    }
}
