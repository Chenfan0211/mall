package com.mall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.station.StationPeriodAvailability;
import com.mall.api.station.StationPeriodAvailabilityReader;
import com.mall.api.user.dto.UserCartItemDTO;
import com.mall.api.user.vo.UserCartAddVO;
import com.mall.api.user.vo.UserCartQueryVO;
import com.mall.api.user.vo.UserCartUpdateVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.user.convert.UserConvert;
import com.mall.user.entity.OrdCart;
import com.mall.user.entity.PrdProduct;
import com.mall.user.entity.PrdSku;
import com.mall.user.entity.SalePublishPeriod;
import com.mall.user.entity.SalePublishSku;
import com.mall.user.mapper.OrdCartMapper;
import com.mall.user.mapper.PrdProductMapper;
import com.mall.user.mapper.PrdSkuMapper;
import com.mall.user.mapper.SalePublishPeriodMapper;
import com.mall.user.mapper.SalePublishSkuMapper;
import com.mall.user.mapper.UsrUserMapper;
import com.mall.user.service.UserCartService;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserCartServiceImpl extends UserReadSupport implements UserCartService {

    private static final Long ENABLED = 1L;
    private static final Long PERIOD_ONLINE = 20L;
    private static final Long CART_SELECTED = 1L;
    private static final Long CART_NOT_SELECTED = 0L;
    private static final Long CART_VALID = 1L;
    private static final Long CART_INVALID = 2L;

    private final OrdCartMapper cartMapper;
    private final SalePublishPeriodMapper periodMapper;
    private final SalePublishSkuMapper publishSkuMapper;
    private final PrdProductMapper productMapper;
    private final PrdSkuMapper skuMapper;
    private final UserConvert userConvert;
    private final StationPeriodAvailabilityReader stationPeriodAvailabilityReader;
    private final UsrUserMapper userMapper;

    public UserCartServiceImpl(
            final OrdCartMapper cartMapper,
            final SalePublishPeriodMapper periodMapper,
            final SalePublishSkuMapper publishSkuMapper,
            final PrdProductMapper productMapper,
            final PrdSkuMapper skuMapper,
            final UserConvert userConvert,
            final StationPeriodAvailabilityReader stationPeriodAvailabilityReader,
            final UsrUserMapper userMapper) {
        this.cartMapper = cartMapper;
        this.periodMapper = periodMapper;
        this.publishSkuMapper = publishSkuMapper;
        this.productMapper = productMapper;
        this.skuMapper = skuMapper;
        this.userConvert = userConvert;
        this.stationPeriodAvailabilityReader = stationPeriodAvailabilityReader;
        this.userMapper = userMapper;
    }

    @Override
    public PageResult<UserCartItemDTO> pageCartItems(final Long userId, final UserCartQueryVO query) {
        final UserCartQueryVO safeQuery = query == null ? new UserCartQueryVO() : query;
        if (userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        final LambdaQueryWrapper<OrdCart> wrapper = new LambdaQueryWrapper<OrdCart>()
                .eq(OrdCart::getUserId, userId)
                .eq(safeQuery.getCityId() != null, OrdCart::getCityId, safeQuery.getCityId())
                .eq(safeQuery.getStationId() != null, OrdCart::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getSelectedFlag() != null, OrdCart::getSelectedFlag, safeQuery.getSelectedFlag())
                .eq(safeQuery.getValidStatus() != null, OrdCart::getValidStatus, safeQuery.getValidStatus())
                .orderByDesc(OrdCart::getId);
        final Page<OrdCart> page = cartMapper.selectPage(Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()),
                wrapper);
        if (page.getRecords().isEmpty()) {
            return PageResult.of(page.getTotal(), Collections.emptyList());
        }
        return PageResult.of(page.getTotal(), enrichCartItems(page.getRecords()));
    }

    @Override
    @Transactional
    public UserCartItemDTO addCartItem(final Long userId, final UserCartAddVO request) {
        if (request == null || userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "购物车商品不能为空");
        }
        if (userMapper.lockById(userId) == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "用户不存在或已失效");
        }
        final StationPeriodAvailability availability = stationPeriodAvailabilityReader
                .requireAvailable(request.getStationId(), request.getPeriodId());
        final SalePublishSku publishSku = validatePublishSku(request);
        final LocalDateTime now = LocalDateTime.now();
        final OrdCart existing = cartMapper.selectOne(new LambdaQueryWrapper<OrdCart>()
                .eq(OrdCart::getUserId, userId)
                .eq(OrdCart::getStationId, request.getStationId())
                .eq(OrdCart::getPeriodId, request.getPeriodId())
                .eq(OrdCart::getSkuId, request.getSkuId()));
        final long activeCartQty = activeCartQty(userId, request.getPeriodId(), request.getSkuId(), null);
        validateQuantity(publishSku, activeCartQty + request.getQty());
        final OrdCart cart = new OrdCart();
        prepareCreate(cart, IdWorker.getId(), now);
        cart.setUserId(userId);
        cart.setCityId(availability.cityId());
        cart.setStationId(availability.stationId());
        cart.setPeriodId(request.getPeriodId());
        cart.setProductId(publishSku.getProductId());
        cart.setSkuId(request.getSkuId());
        cart.setQty(request.getQty());
        cart.setSelectedFlag(CART_SELECTED);
        cart.setValidStatus(CART_VALID);
        cartMapper.upsertIncrement(cart);
        if (existing != null) {
            existing.setQty(zeroIfNull(existing.getQty()) + request.getQty());
            existing.setCityId(availability.cityId());
            existing.setProductId(publishSku.getProductId());
            existing.setSelectedFlag(CART_SELECTED);
            existing.setValidStatus(CART_VALID);
            prepareUpdate(existing, now);
            return enrichCartItem(existing);
        }
        return enrichCartItem(cart);
    }

    @Override
    @Transactional
    public UserCartItemDTO updateCartItem(final Long id, final Long userId, final UserCartUpdateVO request) {
        if (userId == null || userMapper.lockById(userId) == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "用户不存在或已失效");
        }
        final OrdCart cart = loadUserCart(id, userId, request);
        final LocalDateTime now = LocalDateTime.now();
        if (request.getQty() != null) {
            final SalePublishSku publishSku = loadPublishSku(cart);
            final long otherCartQty = activeCartQty(userId, cart.getPeriodId(), cart.getSkuId(), cart.getId());
            validateQuantity(publishSku, otherCartQty + request.getQty());
            cart.setQty(request.getQty());
        }
        if (request.getSelectedFlag() != null) {
            if (!Objects.equals(request.getSelectedFlag(), CART_SELECTED)
                    && !Objects.equals(request.getSelectedFlag(), CART_NOT_SELECTED)) {
                throw new BusinessException(CommonErrorCode.PARAM_ERROR, "选中状态只能为0或1");
            }
            cart.setSelectedFlag(request.getSelectedFlag());
        }
        prepareUpdate(cart, now);
        cartMapper.updateById(cart);
        return enrichCartItem(cart);
    }

    @Override
    @Transactional
    public UserCartItemDTO removeCartItem(final Long id, final Long userId, final UserCartUpdateVO request) {
        final OrdCart cart = loadUserCart(id, userId, request);
        final LocalDateTime now = LocalDateTime.now();
        cart.setSelectedFlag(CART_NOT_SELECTED);
        cart.setValidStatus(CART_INVALID);
        prepareUpdate(cart, now);
        cartMapper.updateById(cart);
        return enrichCartItem(cart);
    }

    private SalePublishSku validatePublishSku(final UserCartAddVO request) {
        final SalePublishPeriod period = periodMapper.selectById(request.getPeriodId());
        if (period == null || !PERIOD_ONLINE.equals(period.getStatus())) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "团期不存在或未发布");
        }
        final LocalDateTime now = LocalDateTime.now();
        if (period.getSaleStartTime() != null && period.getSaleStartTime().isAfter(now)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "团期还未开始销售");
        }
        if (period.getActualCutoffTime() != null && period.getActualCutoffTime().isBefore(now)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "团期已截团");
        }
        final SalePublishSku publishSku = publishSkuMapper.selectOne(new LambdaQueryWrapper<SalePublishSku>()
                .eq(SalePublishSku::getPeriodId, request.getPeriodId())
                .eq(SalePublishSku::getSkuId, request.getSkuId())
                .eq(SalePublishSku::getStatus, ENABLED));
        if (publishSku == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "团期商品不存在或已下架");
        }
        validateQuantity(publishSku, request.getQty());
        return publishSku;
    }

    private SalePublishSku loadPublishSku(final OrdCart cart) {
        final SalePublishSku publishSku = publishSkuMapper.selectOne(new LambdaQueryWrapper<SalePublishSku>()
                .eq(SalePublishSku::getPeriodId, cart.getPeriodId())
                .eq(SalePublishSku::getProductId, cart.getProductId())
                .eq(SalePublishSku::getSkuId, cart.getSkuId())
                .eq(SalePublishSku::getStatus, ENABLED));
        if (publishSku == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "团期商品不存在或已下架");
        }
        return publishSku;
    }

    private void validateQuantity(final SalePublishSku publishSku, final long quantity) {
        if (quantity <= 0L) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "购物车数量必须大于0");
        }
        final long limitQty = zeroIfNull(publishSku.getLimitQty());
        if (limitQty > 0L && quantity > limitQty) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "超过该商品限购数量");
        }
        final long minBuyQty = Math.max(1L, zeroIfNull(publishSku.getMinBuyQty()));
        if (quantity < minBuyQty) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "未达到该商品起售数量");
        }
        final Long availableQty = Math.max(0L, zeroIfNull(publishSku.getPlannedStockQty())
                - zeroIfNull(publishSku.getSoldQty()) - zeroIfNull(publishSku.getLockedQty()));
        if (availableQty < quantity) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "商品可售数量不足");
        }
    }

    private OrdCart loadUserCart(final Long id, final Long userId, final UserCartUpdateVO request) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "购物车ID不能为空");
        }
        if (request == null || userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        final OrdCart cart = cartMapper.selectById(id);
        if (cart == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "购物车商品不存在");
        }
        if (!userId.equals(cart.getUserId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "不能操作其他用户购物车");
        }
        return cart;
    }

    private UserCartItemDTO enrichCartItem(final OrdCart cart) {
        return enrichCartItems(java.util.List.of(cart)).get(0);
    }

    private java.util.List<UserCartItemDTO> enrichCartItems(final java.util.List<OrdCart> carts) {
        final Map<Long, PrdProduct> productMap = productMapper.selectBatchIds(carts.stream()
                        .map(OrdCart::getProductId)
                        .distinct()
                        .toList())
                .stream()
                .collect(Collectors.toMap(PrdProduct::getId, Function.identity()));
        final Map<Long, PrdSku> skuMap = skuMapper.selectBatchIds(carts.stream()
                        .map(OrdCart::getSkuId)
                        .distinct()
                        .toList())
                .stream()
                .collect(Collectors.toMap(PrdSku::getId, Function.identity()));
        final Map<String, SalePublishSku> publishSkuMap = publishSkuMapper.selectList(
                        new LambdaQueryWrapper<SalePublishSku>()
                                .in(SalePublishSku::getPeriodId, carts.stream()
                                        .map(OrdCart::getPeriodId)
                                        .distinct()
                                        .toList())
                                .in(SalePublishSku::getSkuId, carts.stream()
                                        .map(OrdCart::getSkuId)
                                        .distinct()
                                        .toList()))
                .stream()
                .collect(Collectors.toMap(item -> item.getPeriodId() + ":" + item.getSkuId(), Function.identity(),
                        (left, right) -> left));
        return carts.stream()
                .map(cart -> enrichCart(cart, productMap.get(cart.getProductId()), skuMap.get(cart.getSkuId()),
                        publishSkuMap.get(cart.getPeriodId() + ":" + cart.getSkuId())))
                .toList();
    }

    private UserCartItemDTO enrichCart(
            final OrdCart cart,
            final PrdProduct product,
            final PrdSku sku,
            final SalePublishSku publishSku) {
        final UserCartItemDTO dto = userConvert.toCartItemDTO(cart);
        if (product != null) {
            dto.setProductName(product.getProductName());
            dto.setMainImageUrl(product.getMainImageUrl());
        }
        if (sku != null) {
            dto.setSkuName(sku.getSkuName());
        }
        if (publishSku != null) {
            dto.setSalePrice(publishSku.getSalePrice());
        }
        return dto;
    }

    private Long zeroIfNull(final Long value) {
        return value == null ? 0L : value;
    }

    private long activeCartQty(
            final Long userId,
            final Long periodId,
            final Long skuId,
            final Long excludedCartId) {
        return cartMapper.selectList(new LambdaQueryWrapper<OrdCart>()
                        .eq(OrdCart::getUserId, userId)
                        .eq(OrdCart::getPeriodId, periodId)
                        .eq(OrdCart::getSkuId, skuId)
                        .eq(OrdCart::getValidStatus, CART_VALID)
                        .ne(excludedCartId != null, OrdCart::getId, excludedCartId))
                .stream()
                .mapToLong(item -> zeroIfNull(item.getQty()))
                .sum();
    }
}
