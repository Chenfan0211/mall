package com.mall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.api.trade.dto.FulfillmentTrackDTO;
import com.mall.api.trade.dto.OrderDTO;
import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.api.trade.vo.OrderDeliveryConfirmCommandVO;
import com.mall.api.station.StationPeriodAvailability;
import com.mall.api.station.StationPeriodAvailabilityReader;
import com.mall.api.user.vo.UserActionVO;
import com.mall.api.user.vo.UserOrderCancelVO;
import com.mall.api.user.vo.UserOrderQueryVO;
import com.mall.api.user.vo.UserOrderSubmitVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.user.convert.UserConvert;
import com.mall.user.entity.OrdCart;
import com.mall.user.entity.OrdFulfillmentTrack;
import com.mall.user.entity.OrdOrder;
import com.mall.user.entity.OrdOrderItem;
import com.mall.user.entity.OrdOrderStatusLog;
import com.mall.user.entity.PayTrade;
import com.mall.user.entity.PrdProduct;
import com.mall.user.entity.PrdSku;
import com.mall.user.entity.SalePublishPeriod;
import com.mall.user.entity.SalePublishSku;
import com.mall.user.mapper.OrdFulfillmentTrackMapper;
import com.mall.user.mapper.OrdCartMapper;
import com.mall.user.mapper.OrdOrderItemMapper;
import com.mall.user.mapper.OrdOrderMapper;
import com.mall.user.mapper.OrdOrderStatusLogMapper;
import com.mall.user.mapper.PayTradeMapper;
import com.mall.user.mapper.PrdProductMapper;
import com.mall.user.mapper.PrdSkuMapper;
import com.mall.user.mapper.SalePublishPeriodMapper;
import com.mall.user.mapper.SalePublishSkuMapper;
import com.mall.user.mapper.UsrUserMapper;
import com.mall.user.service.UserOrderService;
import com.mall.user.service.TradeDeliveryConfirmationGateway;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class UserOrderServiceImpl extends UserReadSupport implements UserOrderService {

    private static final Long CART_SELECTED = 1L;
    private static final Long CART_VALID = 1L;
    private static final Long CART_INVALID = 2L;
    private static final Long TRADE_WAIT_PAY = 10L;
    private static final Long TRADE_PAID = 20L;
    private static final Long TRADE_CLOSED = 30L;
    private static final Long TRADE_CANCELLED = 40L;
    private static final Long TRADE_COMPLETED = 50L;
    private static final Long PAY_UNPAID = 10L;
    private static final Long PAY_PAID = 30L;
    private static final Long FULFILL_WAIT_CUTOFF = 10L;
    private static final Long FULFILL_WAIT_PICKUP = 60L;
    private static final Long FULFILL_COMPLETED = 70L;
    private static final Long PERIOD_ONLINE = 20L;
    private static final Long PUBLISH_SKU_ENABLED = 1L;
    private static final Long STATUS_LINE_TRADE = 1L;
    private static final Long STATUS_LINE_FULFILL = 3L;
    private static final Long OPERATOR_USER = 1L;
    private static final Long PAY_TRADE_WAIT = 10L;
    private static final Long PAY_TRADE_PAID = 30L;
    private static final Long PAY_TRADE_CLOSED = 50L;
    private static final Long INVENTORY_LOCKING = 10L;
    private static final Long INVENTORY_RELEASE_REQUESTED = 70L;
    private static final DateTimeFormatter NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrdOrderMapper orderMapper;
    private final OrdOrderItemMapper orderItemMapper;
    private final OrdFulfillmentTrackMapper fulfillmentTrackMapper;
    private final OrdCartMapper cartMapper;
    private final SalePublishPeriodMapper periodMapper;
    private final SalePublishSkuMapper publishSkuMapper;
    private final PrdProductMapper productMapper;
    private final PrdSkuMapper skuMapper;
    private final OrdOrderStatusLogMapper orderStatusLogMapper;
    private final PayTradeMapper payTradeMapper;
    private final UserConvert userConvert;
    private final OutboxPublisher outboxPublisher;
    private final StationPeriodAvailabilityReader stationPeriodAvailabilityReader;
    private final TradeDeliveryConfirmationGateway deliveryConfirmationGateway;
    private final UsrUserMapper userMapper;

    public UserOrderServiceImpl(
            final OrdOrderMapper orderMapper,
            final OrdOrderItemMapper orderItemMapper,
            final OrdFulfillmentTrackMapper fulfillmentTrackMapper,
            final OrdCartMapper cartMapper,
            final SalePublishPeriodMapper periodMapper,
            final SalePublishSkuMapper publishSkuMapper,
            final PrdProductMapper productMapper,
            final PrdSkuMapper skuMapper,
            final OrdOrderStatusLogMapper orderStatusLogMapper,
            final PayTradeMapper payTradeMapper,
            final UserConvert userConvert,
            final OutboxPublisher outboxPublisher,
            final StationPeriodAvailabilityReader stationPeriodAvailabilityReader,
            final TradeDeliveryConfirmationGateway deliveryConfirmationGateway,
            final UsrUserMapper userMapper) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.fulfillmentTrackMapper = fulfillmentTrackMapper;
        this.cartMapper = cartMapper;
        this.periodMapper = periodMapper;
        this.publishSkuMapper = publishSkuMapper;
        this.productMapper = productMapper;
        this.skuMapper = skuMapper;
        this.orderStatusLogMapper = orderStatusLogMapper;
        this.payTradeMapper = payTradeMapper;
        this.userConvert = userConvert;
        this.outboxPublisher = outboxPublisher;
        this.stationPeriodAvailabilityReader = stationPeriodAvailabilityReader;
        this.deliveryConfirmationGateway = deliveryConfirmationGateway;
        this.userMapper = userMapper;
    }

    @Override
    public PageResult<OrderDTO> pageOrders(final Long userId, final UserOrderQueryVO query) {
        final UserOrderQueryVO safeQuery = validateQuery(userId, query);
        final LambdaQueryWrapper<OrdOrder> wrapper = new LambdaQueryWrapper<OrdOrder>()
                .eq(OrdOrder::getUserId, userId)
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(OrdOrder::getOrderNo, safeQuery.getKeyword())
                        .or()
                        .like(OrdOrder::getPickupName, safeQuery.getKeyword())
                        .or()
                        .like(OrdOrder::getPickupMobile, safeQuery.getKeyword()))
                .eq(safeQuery.getTradeStatus() != null, OrdOrder::getTradeStatus, safeQuery.getTradeStatus())
                .eq(safeQuery.getPayStatus() != null, OrdOrder::getPayStatus, safeQuery.getPayStatus())
                .eq(safeQuery.getFulfillStatus() != null, OrdOrder::getFulfillStatus,
                        safeQuery.getFulfillStatus())
                .orderByDesc(OrdOrder::getId);
        return toPage(safeQuery, orderMapper, wrapper, userConvert::toOrderDTO);
    }

    @Override
    @Transactional
    public OrderDTO submitOrder(final Long userId, final UserOrderSubmitVO request) {
        validateSubmitRequest(userId, request);
        final OrdOrder exists = orderMapper.selectOne(new LambdaQueryWrapper<OrdOrder>()
                .eq(OrdOrder::getIdempotentKey, request.getIdempotentKey()));
        if (exists != null) {
            if (!userId.equals(exists.getUserId())) {
                throw new BusinessException(CommonErrorCode.FORBIDDEN, "不能复用其他用户下单幂等键");
            }
            return userConvert.toOrderDTO(exists);
        }
        lockUser(userId);
        final List<OrdCart> carts = listOrderCarts(userId, request);
        final StationPeriodAvailability availability = validateStationPeriodAvailability(request, carts);
        validateCumulativePurchaseLimits(userId, carts);
        final LocalDateTime now = LocalDateTime.now();
        final OrdOrder order = buildOrder(userId, request, availability, carts, IdWorker.getId(), buildNo("ORD", now), now);
        orderMapper.insert(order);
        insertOrderItems(order, carts, now);
        invalidateCarts(carts, now);
        enqueueInventoryLockRequested(order, request.getIdempotentKey(), carts, now);
        return userConvert.toOrderDTO(order);
    }

    @Override
    public OrderDTO getOrder(final Long id, final Long userId) {
        return userConvert.toOrderDTO(loadUserOrder(id, userId));
    }

    @Override
    @Transactional
    public OrderDTO cancelWaitPayOrder(final Long id, final Long userId, final UserOrderCancelVO request) {
        if (request == null || userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        if (!StringUtils.hasText(request.getCancelReason())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "取消原因不能为空");
        }
        final OrdOrder order = loadUserOrder(id, userId);
        if (Objects.equals(order.getTradeStatus(), TRADE_CLOSED)) {
            return userConvert.toOrderDTO(order);
        }
        if (!Objects.equals(order.getTradeStatus(), TRADE_WAIT_PAY) || !Objects.equals(order.getPayStatus(),
                PAY_UNPAID)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "只有未支付订单才能用户取消");
        }
        final LocalDateTime now = LocalDateTime.now();
        final Long beforeTradeStatus = order.getTradeStatus();
        order.setTradeStatus(TRADE_CANCELLED);
        order.setPayStatus(PAY_UNPAID);
        order.setCancelReason(request.getCancelReason());
        enqueueInventoryReleaseRequested(order, listOrderItems(order.getId()), now);
        order.setInventoryLockStatus(INVENTORY_RELEASE_REQUESTED);
        order.setInventoryLockNextRetryTime(null);
        prepareUpdate(order, now);
        orderMapper.updateById(order);
        closeWaitingPayments(order, now);
        insertStatusLog(order.getId(), null, beforeTradeStatus, STATUS_LINE_TRADE, TRADE_CANCELLED,
                request.getCancelReason(), userId, now);
        return userConvert.toOrderDTO(order);
    }

    @Override
    @Transactional
    public Boolean confirmOrderReceipt(final Long id, final Long userId, final UserActionVO request) {
        if (request == null || request.getOrderItemId() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "商品行ID不能为空");
        }
        requireActionUserId(userId, request);
        if (request.getDeliveryStationId() == null || request.getPickedQty() == null || request.getPickedQty() <= 0L
                || !StringUtils.hasText(request.getIdempotentKey())) throw new BusinessException(CommonErrorCode.PARAM_ERROR, "配送批次、确认数量和幂等键不能为空");
        final OrderDeliveryConfirmCommandVO command = new OrderDeliveryConfirmCommandVO();
        command.setOrderId(id); command.setOrderItemId(request.getOrderItemId()); command.setDeliveryStationId(request.getDeliveryStationId());
        command.setQty(request.getPickedQty()); command.setSourceType(OrderDeliveryConfirmCommandVO.SOURCE_USER); command.setIdempotentKey(request.getIdempotentKey());
        command.setRemark(request.getReason()); command.setOperatorContext(new OrderDeliveryConfirmCommandVO.OperatorContext());
        deliveryConfirmationGateway.confirm(command, userId);
        return true;
    }

    @Override
    @Transactional
    public Boolean reorder(final Long id, final Long userId, final UserActionVO request) {
        requireActionUserId(userId, request);
        lockUser(userId);
        final OrdOrder order = loadUserOrder(id, userId);
        if (!Objects.equals(order.getTradeStatus(), TRADE_COMPLETED)
                && !Objects.equals(order.getTradeStatus(), TRADE_CLOSED)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "仅已完成或已取消订单支持再次购买");
        }
        final List<OrdOrderItem> items = listOrderItems(order.getId());
        if (items.isEmpty()) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "原订单没有可再次购买的商品");
        }
        final LocalDateTime now = LocalDateTime.now();
        for (final OrdOrderItem item : items) {
            if (safeQty(item.getQty()) <= 0L) {
                continue;
            }
            final SalePublishSku publishSku = loadCurrentPublishSku(order, item, now);
            upsertCartItem(order, item, publishSku, request, now);
        }
        return true;
    }

    @Override
    public PageResult<OrderItemDTO> pageOrderItems(final Long userId, final UserOrderQueryVO query) {
        final UserOrderQueryVO safeQuery = validateQuery(userId, query);
        final List<Long> orderIds = listUserOrderIds(userId);
        if (orderIds.isEmpty()) {
            return PageResult.of(0L, List.of());
        }
        final Long total = orderItemMapper.countUserOrderItems(orderIds, safeQuery.getKeyword(),
                safeQuery.getFulfillStatus());
        if (total == null || total <= 0L) {
            return PageResult.of(0L, List.of());
        }
        final Long pageNum = safeQuery.getPageNum() == null || safeQuery.getPageNum() <= 0L
                ? 1L : safeQuery.getPageNum();
        final Long pageSize = safeQuery.getPageSize() == null || safeQuery.getPageSize() <= 0L
                ? 20L : safeQuery.getPageSize();
        final Long offset = (pageNum - 1L) * pageSize;
        return PageResult.of(total, orderItemMapper.listUserOrderItems(orderIds, safeQuery.getKeyword(),
                safeQuery.getFulfillStatus(), offset, pageSize));
    }

    @Override
    public List<FulfillmentTrackDTO> listFulfillmentTracks(final Long orderId, final Long userId) {
        loadUserOrder(orderId, userId);
        return fulfillmentTrackMapper.selectList(new LambdaQueryWrapper<OrdFulfillmentTrack>()
                        .eq(OrdFulfillmentTrack::getOrderId, orderId)
                        .orderByAsc(OrdFulfillmentTrack::getId))
                .stream()
                .map(userConvert::toFulfillmentTrackDTO)
                .toList();
    }

    private UserOrderQueryVO validateQuery(final Long userId, final UserOrderQueryVO query) {
        if (query == null || userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        return query;
    }

    private OrdOrder loadUserOrder(final Long id, final Long userId) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单ID不能为空");
        }
        if (userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        final OrdOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单不存在");
        }
        if (!userId.equals(order.getUserId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "不能查看其他用户订单");
        }
        return order;
    }

    private Long requireActionUserId(final Long userId, final UserActionVO request) {
        if (request == null || userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        return userId;
    }

    private List<OrdOrderItem> listOrderItems(final Long orderId) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrdOrderItem>()
                .eq(OrdOrderItem::getOrderId, orderId)
                .orderByAsc(OrdOrderItem::getId));
    }

    private void validateSubmitRequest(final Long userId, final UserOrderSubmitVO request) {
        if (request == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单提交参数不能为空");
        }
        if (userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        if (request.getStationId() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "自提点不能为空");
        }
        if (!StringUtils.hasText(request.getPickupName()) || !StringUtils.hasText(request.getPickupMobile())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "提货人信息不能为空");
        }
        if (!StringUtils.hasText(request.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "幂等键不能为空");
        }
    }

    private List<OrdCart> listOrderCarts(final Long userId, final UserOrderSubmitVO request) {
        final LambdaQueryWrapper<OrdCart> wrapper = new LambdaQueryWrapper<OrdCart>()
                .eq(OrdCart::getUserId, userId)
                .eq(OrdCart::getStationId, request.getStationId())
                .eq(OrdCart::getSelectedFlag, CART_SELECTED)
                .eq(OrdCart::getValidStatus, CART_VALID)
                .in(!CollectionUtils.isEmpty(request.getCartItemIds()), OrdCart::getId, request.getCartItemIds());
        final List<OrdCart> carts = cartMapper.selectList(wrapper);
        if (carts.isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "请选择要结算的购物车商品");
        }
        if (!CollectionUtils.isEmpty(request.getCartItemIds()) && carts.size() != request.getCartItemIds().size()) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "购物车商品状态已变化");
        }
        return carts;
    }

    private void lockUser(final Long userId) {
        if (userMapper.lockById(userId) == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "用户不存在或已失效");
        }
    }

    private void validateCumulativePurchaseLimits(final Long userId, final List<OrdCart> carts) {
        final List<OrdOrder> activeOrders = orderMapper.selectList(new LambdaQueryWrapper<OrdOrder>()
                .eq(OrdOrder::getUserId, userId)
                .in(OrdOrder::getTradeStatus, List.of(TRADE_WAIT_PAY, TRADE_PAID, TRADE_COMPLETED)));
        final List<Long> activeOrderIds = activeOrders.stream().map(OrdOrder::getId).toList();
        final List<OrdOrderItem> activeItems = activeOrderIds.isEmpty()
                ? List.of()
                : orderItemMapper.selectList(new LambdaQueryWrapper<OrdOrderItem>()
                        .in(OrdOrderItem::getOrderId, activeOrderIds));
        final Map<String, Long> cumulativeQty = new LinkedHashMap<>();
        for (final OrdOrderItem item : activeItems) {
            cumulativeQty.merge(item.getPeriodId() + ":" + item.getSkuId(), safeQty(item.getQty()), Long::sum);
        }
        for (final OrdCart cart : carts) {
            cumulativeQty.merge(cart.getPeriodId() + ":" + cart.getSkuId(), safeQty(cart.getQty()), Long::sum);
        }
        final Map<String, SalePublishSku> checkedSkus = new LinkedHashMap<>();
        for (final OrdCart cart : carts) {
            final String key = cart.getPeriodId() + ":" + cart.getSkuId();
            final SalePublishSku publishSku = checkedSkus.computeIfAbsent(key, ignored -> loadPublishSku(cart));
            final long limitQty = safeQty(publishSku.getLimitQty());
            if (limitQty > 0L && cumulativeQty.getOrDefault(key, 0L) > limitQty) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "超过该商品限购数量");
            }
        }
    }

    private StationPeriodAvailability validateStationPeriodAvailability(
            final UserOrderSubmitVO request, final List<OrdCart> carts) {
        StationPeriodAvailability resolved = null;
        for (final OrdCart cart : carts) {
            final StationPeriodAvailability availability = stationPeriodAvailabilityReader
                    .requireAvailable(request.getStationId(), cart.getPeriodId());
            if (!Objects.equals(cart.getStationId(), availability.stationId())
                    || !Objects.equals(cart.getCityId(), availability.cityId())) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "购物车自提点归属已变化");
            }
            if (resolved == null) {
                resolved = availability;
                continue;
            }
            if (!Objects.equals(resolved.cityId(), availability.cityId())
                    || !Objects.equals(resolved.regionId(), availability.regionId())
                    || !Objects.equals(resolved.leaderId(), availability.leaderId())) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "购物车团期归属不一致");
            }
        }
        return resolved;
    }

    private SalePublishSku loadCurrentPublishSku(
            final OrdOrder order,
            final OrdOrderItem item,
            final LocalDateTime now) {
        final SalePublishPeriod period = periodMapper.selectOne(new LambdaQueryWrapper<SalePublishPeriod>()
                .eq(SalePublishPeriod::getCityId, order.getCityId())
                .eq(SalePublishPeriod::getStatus, PERIOD_ONLINE)
                .le(SalePublishPeriod::getSaleStartTime, now)
                .ge(SalePublishPeriod::getActualCutoffTime, now)
                .orderByDesc(SalePublishPeriod::getId)
                .last("LIMIT 1"));
        if (period == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前城市暂无可售团期");
        }
        final SalePublishSku publishSku = publishSkuMapper.selectOne(new LambdaQueryWrapper<SalePublishSku>()
                .eq(SalePublishSku::getPeriodId, period.getId())
                .eq(SalePublishSku::getProductId, item.getProductId())
                .eq(SalePublishSku::getSkuId, item.getSkuId())
                .eq(SalePublishSku::getStatus, PUBLISH_SKU_ENABLED)
                .last("LIMIT 1"));
        if (publishSku == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "原订单商品当前不可售");
        }
        final Long availableQty = Math.max(0L, safeQty(publishSku.getPlannedStockQty())
                - safeQty(publishSku.getSoldQty()) - safeQty(publishSku.getLockedQty()));
        if (availableQty < safeQty(item.getQty())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "原订单商品当前库存不足");
        }
        return publishSku;
    }

    private void upsertCartItem(
            final OrdOrder order,
            final OrdOrderItem item,
            final SalePublishSku publishSku,
            final UserActionVO request,
            final LocalDateTime now) {
        final Long stationId = request.getStationId() == null ? order.getStationId() : request.getStationId();
        final StationPeriodAvailability availability = stationPeriodAvailabilityReader
                .requireAvailable(stationId, publishSku.getPeriodId());
        if (!Objects.equals(order.getCityId(), availability.cityId())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "再次购买自提点与团期城市不一致");
        }
        final OrdCart existing = cartMapper.selectOne(new LambdaQueryWrapper<OrdCart>()
                .eq(OrdCart::getUserId, order.getUserId())
                .eq(OrdCart::getStationId, stationId)
                .eq(OrdCart::getPeriodId, publishSku.getPeriodId())
                .eq(OrdCart::getSkuId, item.getSkuId())
                .last("LIMIT 1"));
        if (existing != null) {
            existing.setQty(safeQty(existing.getQty()) + safeQty(item.getQty()));
            existing.setSelectedFlag(CART_SELECTED);
            existing.setValidStatus(CART_VALID);
            prepareUpdate(existing, now);
            cartMapper.updateById(existing);
            return;
        }
        final OrdCart cart = new OrdCart();
        prepareCreate(cart, IdWorker.getId(), now);
        cart.setUserId(order.getUserId());
        cart.setCityId(availability.cityId());
        cart.setStationId(availability.stationId());
        cart.setPeriodId(publishSku.getPeriodId());
        cart.setProductId(item.getProductId());
        cart.setSkuId(item.getSkuId());
        cart.setQty(safeQty(item.getQty()));
        cart.setSelectedFlag(CART_SELECTED);
        cart.setValidStatus(CART_VALID);
        cartMapper.insert(cart);
    }

    private OrdOrder buildOrder(
            final Long userId,
            final UserOrderSubmitVO request,
            final StationPeriodAvailability availability,
            final List<OrdCart> carts,
            final Long orderId,
            final String orderNo,
            final LocalDateTime now) {
        final BigDecimal totalAmount = carts.stream()
                .map(this::calculateCartAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        final OrdOrder order = new OrdOrder();
        prepareCreate(order, orderId, now);
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setRegionId(availability.regionId());
        order.setCityId(availability.cityId());
        order.setStationId(availability.stationId());
        order.setLeaderId(availability.leaderId());
        order.setPickupName(request.getPickupName());
        order.setPickupMobile(request.getPickupMobile());
        order.setTotalAmount(totalAmount);
        order.setPayAmount(totalAmount);
        order.setTradeStatus(TRADE_WAIT_PAY);
        order.setPayStatus(PAY_UNPAID);
        order.setFulfillStatus(FULFILL_WAIT_CUTOFF);
        order.setExpireTime(now.plusMinutes(15L));
        order.setIdempotentKey(request.getIdempotentKey());
        order.setInventoryLockStatus(INVENTORY_LOCKING);
        order.setInventoryLockRetryCount(0L);
        return order;
    }

    private void insertOrderItems(final OrdOrder order, final List<OrdCart> carts, final LocalDateTime now) {
        Long lineNo = 1L;
        for (final OrdCart cart : carts) {
            validateCartForOrder(cart, now);
            final SalePublishSku publishSku = loadPublishSku(cart);
            final PrdProduct product = productMapper.selectById(cart.getProductId());
            final PrdSku sku = skuMapper.selectById(cart.getSkuId());
            final SalePublishPeriod period = periodMapper.selectById(cart.getPeriodId());
            final OrdOrderItem item = new OrdOrderItem();
            prepareCreate(item, IdWorker.getId(), now);
            item.setOrderId(order.getId());
            item.setOrderNo(order.getOrderNo());
            item.setOrderItemNo(order.getOrderNo() + "-" + lineNo);
            item.setPeriodId(cart.getPeriodId());
            item.setProductId(cart.getProductId());
            item.setSkuId(cart.getSkuId());
            item.setSupplierId(publishSku.getSupplierId());
            item.setWarehouseId(period == null || period.getWarehouseId() == null ? 0L : period.getWarehouseId());
            item.setCityId(order.getCityId());
            item.setStationId(order.getStationId());
            item.setProductName(product == null ? "未知商品" : product.getProductName());
            item.setSkuName(sku == null ? "默认规格" : sku.getSkuName());
            item.setSalePrice(publishSku.getSalePrice());
            item.setQty(safeQty(cart.getQty()));
            item.setPickedQty(0L);
            item.setRefundedQty(0L);
            item.setItemAmount(publishSku.getSalePrice().multiply(BigDecimal.valueOf(safeQty(cart.getQty()))));
            item.setFulfillStatus(FULFILL_WAIT_CUTOFF);
            item.setAfterSaleStatus(0L);
            item.setExpectedPickupDate(period == null ? null : period.getDeliveryDate());
            orderItemMapper.insert(item);
            lineNo++;
        }
    }

    private void invalidateCarts(final List<OrdCart> carts, final LocalDateTime now) {
        for (final OrdCart cart : carts) {
            cart.setSelectedFlag(0L);
            cart.setValidStatus(CART_INVALID);
            prepareUpdate(cart, now);
            cartMapper.updateById(cart);
        }
    }

    private void enqueueInventoryLockRequested(final OrdOrder order, final String idempotentKey,
            final List<OrdCart> carts, final LocalDateTime occurredAt) {
        final Map<InventoryItemKey, Long> quantities = new LinkedHashMap<>();
        for (final OrdCart cart : carts) {
            quantities.merge(new InventoryItemKey(cart.getPeriodId(), cart.getSkuId()), safeQty(cart.getQty()),
                    Long::sum);
        }
        final Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", order.getId());
        payload.put("orderNo", order.getOrderNo());
        payload.put("userId", order.getUserId());
        payload.put("idempotentKey", idempotentKey);
        payload.put("items", inventoryItems(quantities));
        outboxPublisher.enqueue(new EventEnvelope("INV-LOCK-" + order.getOrderNo(), null, order.getOrderNo(),
                "INVENTORY_LOCK_REQUESTED", 1, occurredAt, payload));
    }

    private void enqueueInventoryReleaseRequested(final OrdOrder order, final List<OrdOrderItem> orderItems,
            final LocalDateTime occurredAt) {
        if (outboxPublisher == null) {
            throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "库存释放事件发布器未就绪");
        }
        final String bizNo = StringUtils.hasText(order.getOrderNo())
                ? order.getOrderNo() : String.valueOf(order.getId());
        final String requestKey = "ORDER-CANCEL-" + order.getId();
        final Map<InventoryItemKey, Long> quantities = new LinkedHashMap<>();
        for (final OrdOrderItem item : orderItems) {
            quantities.merge(new InventoryItemKey(item.getPeriodId(), item.getSkuId()), safeQty(item.getQty()),
                    Long::sum);
        }
        final Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", order.getId());
        payload.put("orderNo", bizNo);
        payload.put("userId", order.getUserId());
        payload.put("idempotentKey", requestKey);
        payload.put("items", inventoryItems(quantities));
        outboxPublisher.enqueue(new EventEnvelope(
                "INV-RELEASE-" + bizNo + "-" + requestKey,
                null,
                bizNo,
                "INVENTORY_RELEASE_REQUESTED",
                1,
                occurredAt, payload));
    }

    private List<Map<String, Object>> inventoryItems(final Map<InventoryItemKey, Long> quantities) {
        return quantities.entrySet().stream().map(entry -> Map.<String, Object>of(
                "periodId", entry.getKey().periodId(), "skuId", entry.getKey().skuId(),
                "quantity", entry.getValue())).toList();
    }

    private record InventoryItemKey(Long periodId, Long skuId) { }

    private void closeWaitingPayments(final OrdOrder order, final LocalDateTime now) {
        final List<PayTrade> payTrades = payTradeMapper.selectList(new LambdaQueryWrapper<PayTrade>()
                .eq(PayTrade::getOrderId, order.getId())
                .eq(PayTrade::getTradeStatus, PAY_TRADE_WAIT));
        for (final PayTrade payTrade : payTrades) {
            payTrade.setTradeStatus(PAY_TRADE_CLOSED);
            prepareUpdate(payTrade, now);
            payTradeMapper.updateById(payTrade);
        }
    }

    private BigDecimal calculateCartAmount(final OrdCart cart) {
        validateCartForOrder(cart, LocalDateTime.now());
        final SalePublishSku publishSku = loadPublishSku(cart);
        return publishSku.getSalePrice().multiply(BigDecimal.valueOf(cart.getQty()));
    }

    private Long safeQty(final Long qty) {
        return qty == null ? 0L : qty;
    }

    private void enqueueOrderEvent(final OrdOrder order, final String eventType, final LocalDateTime occurredAt) {
        final Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", order.getId());
        payload.put("orderNo", order.getOrderNo());
        payload.put("userId", order.getUserId());
        payload.put("payAmount", order.getPayAmount());
        outboxPublisher.enqueue(new EventEnvelope(
                eventType + "-" + order.getId(), null,
                StringUtils.hasText(order.getOrderNo()) ? order.getOrderNo() : String.valueOf(order.getId()),
                eventType, 1, occurredAt, payload));
    }

    private void validateCartForOrder(final OrdCart cart, final LocalDateTime now) {
        if (cart.getQty() == null || cart.getQty() <= 0L) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "购物车数量必须大于0");
        }
        final SalePublishPeriod period = periodMapper.selectById(cart.getPeriodId());
        if (period == null || !PERIOD_ONLINE.equals(period.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "团期不存在或未发布");
        }
        if (period.getSaleStartTime() != null && period.getSaleStartTime().isAfter(now)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "团期还未开始销售");
        }
        if (period.getActualCutoffTime() != null && period.getActualCutoffTime().isBefore(now)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "团期已截团");
        }
        final SalePublishSku publishSku = loadPublishSku(cart);
        final Long availableQty = Math.max(0L, safeQty(publishSku.getPlannedStockQty())
                - safeQty(publishSku.getSoldQty()) - safeQty(publishSku.getLockedQty()));
        if (availableQty < cart.getQty()) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "商品可售数量不足");
        }
    }

    private SalePublishSku loadPublishSku(final OrdCart cart) {
        final SalePublishSku publishSku = publishSkuMapper.selectOne(new LambdaQueryWrapper<SalePublishSku>()
                .eq(SalePublishSku::getPeriodId, cart.getPeriodId())
                .eq(SalePublishSku::getProductId, cart.getProductId())
                .eq(SalePublishSku::getSkuId, cart.getSkuId()));
        if (publishSku == null || publishSku.getSalePrice() == null || !PUBLISH_SKU_ENABLED.equals(
                publishSku.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "购物车商品价格已失效");
        }
        return publishSku;
    }

    private void insertStatusLog(
            final Long orderId,
            final Long orderItemId,
            final Long beforeStatus,
            final Long statusLine,
            final Long afterStatus,
            final String reason,
            final Long userId,
            final LocalDateTime now) {
        final OrdOrderStatusLog log = new OrdOrderStatusLog();
        prepareCreate(log, IdWorker.getId(), now);
        log.setOrderId(orderId);
        log.setOrderItemId(orderItemId);
        log.setStatusLine(statusLine);
        log.setBeforeStatus(beforeStatus);
        log.setAfterStatus(afterStatus);
        log.setChangeReason(reason);
        log.setOperatorType(OPERATOR_USER);
        log.setOperatorId(userId);
        orderStatusLogMapper.insert(log);
    }

    private String buildNo(final String prefix, final LocalDateTime now) {
        return prefix + now.format(NO_TIME_FORMATTER) + IdWorker.getIdStr();
    }

    private List<Long> listUserOrderIds(final Long userId) {
        return orderMapper.selectList(new LambdaQueryWrapper<OrdOrder>()
                        .eq(OrdOrder::getUserId, userId))
                .stream()
                .map(OrdOrder::getId)
                .toList();
    }
}
