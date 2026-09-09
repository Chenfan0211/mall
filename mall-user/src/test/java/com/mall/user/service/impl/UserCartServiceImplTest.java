package com.mall.user.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.api.user.dto.UserCartItemDTO;
import com.mall.api.station.StationPeriodAvailability;
import com.mall.api.station.StationPeriodAvailabilityReader;
import com.mall.api.user.vo.UserCartAddVO;
import com.mall.api.user.vo.UserCartUpdateVO;
import com.mall.common.exception.BusinessException;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserCartServiceImplTest {

    @Mock
    private OrdCartMapper cartMapper;

    @Mock
    private SalePublishPeriodMapper periodMapper;

    @Mock
    private SalePublishSkuMapper publishSkuMapper;

    @Mock
    private PrdProductMapper productMapper;

    @Mock
    private PrdSkuMapper skuMapper;

    @Mock
    private UserConvert userConvert;

    @Mock
    private StationPeriodAvailabilityReader stationPeriodAvailabilityReader;

    @Mock
    private UsrUserMapper userMapper;

    @InjectMocks
    private UserCartServiceImpl userCartService;

    @BeforeEach
    void setUpAvailability() {
        org.mockito.Mockito.lenient().when(userMapper.lockById(any())).thenReturn(740001L);
        org.mockito.Mockito.lenient().when(stationPeriodAvailabilityReader.requireAvailable(any(), any()))
                .thenReturn(new StationPeriodAvailability(720001L, 440100L, 4401L, 730001L, 755002L));
    }

    @Test
    void addCartItem_existingItem_accumulateQty() {
        final UserCartAddVO request = buildAddRequest();
        final SalePublishSku publishSku = new SalePublishSku();
        publishSku.setPeriodId(755002L);
        publishSku.setSkuId(752001L);
        publishSku.setPlannedStockQty(100L);
        publishSku.setSoldQty(10L);
        publishSku.setLockedQty(0L);
        publishSku.setSalePrice(new BigDecimal("19.9000"));
        final OrdCart cart = new OrdCart();
        cart.setId(760001L);
        cart.setUserId(740001L);
        cart.setPeriodId(755002L);
        cart.setProductId(751001L);
        cart.setSkuId(752001L);
        cart.setQty(2L);
        final UserCartItemDTO dto = new UserCartItemDTO();
        dto.setId(760001L);
        dto.setQty(3L);
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(755002L);
        period.setStatus(20L);
        period.setSaleStartTime(LocalDateTime.now().minusHours(1L));
        period.setActualCutoffTime(LocalDateTime.now().plusHours(1L));
        when(periodMapper.selectById(755002L)).thenReturn(period);
        when(publishSkuMapper.selectOne(any())).thenReturn(publishSku);
        when(cartMapper.selectOne(any())).thenReturn(cart);
        when(cartMapper.selectList(any())).thenReturn(List.of(cart));
        final PrdProduct product = new PrdProduct();
        product.setId(751001L);
        product.setProductName("测试商品");
        final PrdSku sku = new PrdSku();
        sku.setId(752001L);
        sku.setSkuName("测试SKU");
        when(productMapper.selectBatchIds(any())).thenReturn(List.of(product));
        when(skuMapper.selectBatchIds(any())).thenReturn(List.of(sku));
        when(publishSkuMapper.selectList(any())).thenReturn(List.of(publishSku));
        when(userConvert.toCartItemDTO(cart)).thenReturn(dto);

        final UserCartItemDTO result = userCartService.addCartItem(740001L, request);

        assertEquals(3L, cart.getQty());
        assertEquals(3L, result.getQty());
        verify(cartMapper).upsertIncrement(any(OrdCart.class));
    }

    @Test
    void removeCartItem_otherUser_throwForbidden() {
        final UserCartUpdateVO request = new UserCartUpdateVO();
        final OrdCart cart = new OrdCart();
        cart.setId(760001L);
        cart.setUserId(740001L);
        when(cartMapper.selectById(760001L)).thenReturn(cart);

        assertThrows(BusinessException.class, () -> userCartService.removeCartItem(760001L, 740002L, request));
    }

    @Test
    void addCartItem_existingItem_exceedsLimit_throwConflict() {
        final UserCartAddVO request = buildAddRequest();
        final SalePublishSku publishSku = new SalePublishSku();
        publishSku.setPeriodId(755002L);
        publishSku.setSkuId(752001L);
        publishSku.setPlannedStockQty(100L);
        publishSku.setSalePrice(new BigDecimal("19.9000"));
        publishSku.setLimitQty(2L);
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(755002L);
        period.setStatus(20L);
        period.setSaleStartTime(LocalDateTime.now().minusHours(1L));
        period.setActualCutoffTime(LocalDateTime.now().plusHours(1L));
        final OrdCart cart = new OrdCart();
        cart.setId(760001L);
        cart.setUserId(740001L);
        cart.setPeriodId(755002L);
        cart.setProductId(751001L);
        cart.setSkuId(752001L);
        cart.setQty(2L);
        when(periodMapper.selectById(755002L)).thenReturn(period);
        when(publishSkuMapper.selectOne(any())).thenReturn(publishSku);
        when(cartMapper.selectOne(any())).thenReturn(cart);
        when(cartMapper.selectList(any())).thenReturn(List.of(cart));

        assertThrows(BusinessException.class, () -> userCartService.addCartItem(740001L, request));
    }

    @Test
    void addCartItem_limitIncludesOtherActiveCartsForSamePeriodAndSku() {
        final UserCartAddVO request = buildAddRequest();
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(755002L);
        period.setStatus(20L);
        period.setSaleStartTime(LocalDateTime.now().minusHours(1L));
        period.setActualCutoffTime(LocalDateTime.now().plusHours(1L));
        final SalePublishSku publishSku = new SalePublishSku();
        publishSku.setPeriodId(755002L);
        publishSku.setProductId(751001L);
        publishSku.setSkuId(752001L);
        publishSku.setLimitQty(3L);
        publishSku.setPlannedStockQty(100L);
        publishSku.setSalePrice(new BigDecimal("19.9000"));
        final OrdCart currentStationCart = new OrdCart();
        currentStationCart.setId(760001L);
        currentStationCart.setUserId(740001L);
        currentStationCart.setStationId(720001L);
        currentStationCart.setPeriodId(755002L);
        currentStationCart.setProductId(751001L);
        currentStationCart.setSkuId(752001L);
        currentStationCart.setQty(1L);
        currentStationCart.setValidStatus(1L);
        final OrdCart anotherStationCart = new OrdCart();
        anotherStationCart.setId(760002L);
        anotherStationCart.setUserId(740001L);
        anotherStationCart.setStationId(720002L);
        anotherStationCart.setPeriodId(755002L);
        anotherStationCart.setProductId(751001L);
        anotherStationCart.setSkuId(752001L);
        anotherStationCart.setQty(2L);
        anotherStationCart.setValidStatus(1L);
        when(periodMapper.selectById(755002L)).thenReturn(period);
        when(publishSkuMapper.selectOne(any())).thenReturn(publishSku);
        when(cartMapper.selectOne(any())).thenReturn(currentStationCart);
        when(cartMapper.selectList(any())).thenReturn(List.of(currentStationCart, anotherStationCart));
        assertThrows(BusinessException.class, () -> userCartService.addCartItem(740001L, request));
    }

    @Test
    void addCartItem_derivesCityAndProductFromAuthoritativeRecords() {
        final UserCartAddVO request = buildAddRequest();
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(755002L);
        period.setCityId(440100L);
        period.setStatus(20L);
        period.setSaleStartTime(LocalDateTime.now().minusHours(1L));
        period.setActualCutoffTime(LocalDateTime.now().plusHours(1L));
        final SalePublishSku publishSku = new SalePublishSku();
        publishSku.setPeriodId(755002L);
        publishSku.setProductId(751001L);
        publishSku.setSkuId(752001L);
        publishSku.setPlannedStockQty(100L);
        publishSku.setSalePrice(new BigDecimal("19.9000"));
        when(periodMapper.selectById(755002L)).thenReturn(period);
        when(publishSkuMapper.selectOne(any())).thenReturn(publishSku);
        when(cartMapper.selectOne(any())).thenReturn(null);
        when(productMapper.selectBatchIds(any())).thenReturn(List.of());
        when(skuMapper.selectBatchIds(any())).thenReturn(List.of());
        when(publishSkuMapper.selectList(any())).thenReturn(List.of(publishSku));
        when(userConvert.toCartItemDTO(any())).thenReturn(new UserCartItemDTO());

        userCartService.addCartItem(740001L, request);

        final ArgumentCaptor<OrdCart> cart = ArgumentCaptor.forClass(OrdCart.class);
        verify(cartMapper).upsertIncrement(cart.capture());
        assertEquals(440100L, cart.getValue().getCityId());
        assertEquals(751001L, cart.getValue().getProductId());
    }

    @Test
    void updateCartItem_limitIncludesOtherActiveCarts() {
        final UserCartUpdateVO request = new UserCartUpdateVO();
        request.setQty(2L);
        final OrdCart current = new OrdCart();
        current.setId(760001L);
        current.setUserId(740001L);
        current.setPeriodId(755002L);
        current.setProductId(751001L);
        current.setSkuId(752001L);
        current.setQty(1L);
        current.setValidStatus(1L);
        final OrdCart other = new OrdCart();
        other.setId(760002L);
        other.setUserId(740001L);
        other.setPeriodId(755002L);
        other.setProductId(751001L);
        other.setSkuId(752001L);
        other.setQty(2L);
        other.setValidStatus(1L);
        final SalePublishSku publishSku = new SalePublishSku();
        publishSku.setPeriodId(755002L);
        publishSku.setProductId(751001L);
        publishSku.setSkuId(752001L);
        publishSku.setLimitQty(3L);
        publishSku.setPlannedStockQty(100L);
        when(cartMapper.selectById(760001L)).thenReturn(current);
        when(cartMapper.selectList(any())).thenReturn(List.of(current, other));
        when(publishSkuMapper.selectOne(any())).thenReturn(publishSku);

        assertThrows(BusinessException.class,
                () -> userCartService.updateCartItem(760001L, 740001L, request));
    }

    private UserCartAddVO buildAddRequest() {
        final UserCartAddVO request = new UserCartAddVO();
        request.setStationId(720001L);
        request.setPeriodId(755002L);
        request.setSkuId(752001L);
        request.setQty(1L);
        return request;
    }
}
