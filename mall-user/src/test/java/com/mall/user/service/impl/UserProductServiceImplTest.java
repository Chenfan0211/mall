package com.mall.user.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.product.dto.CategoryDTO;
import com.mall.api.product.dto.ProductDTO;
import com.mall.api.user.dto.UserProductCardDTO;
import com.mall.api.user.dto.UserProductDetailDTO;
import com.mall.api.user.dto.UserProductPurchaseRecordDTO;
import com.mall.api.user.dto.UserProductReviewStatsDTO;
import com.mall.api.user.vo.UserProductQueryVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.user.convert.UserConvert;
import com.mall.user.entity.PrdCategory;
import com.mall.user.entity.PrdProduct;
import com.mall.user.entity.PrdSku;
import com.mall.user.entity.SaleActivityPublishItem;
import com.mall.user.entity.SalePublishPeriod;
import com.mall.user.entity.SalePublishProductItem;
import com.mall.user.entity.SalePublishSku;
import com.mall.user.entity.SysFileAsset;
import com.mall.user.entity.UsrComment;
import com.mall.user.mapper.OrdOrderItemMapper;
import com.mall.user.mapper.OrdOrderMapper;
import com.mall.user.mapper.PrdCategoryMapper;
import com.mall.user.mapper.PrdProductMapper;
import com.mall.user.mapper.PrdSkuMapper;
import com.mall.user.mapper.SaleActivityPublishItemMapper;
import com.mall.user.mapper.SalePublishPeriodMapper;
import com.mall.user.mapper.SalePublishProductItemMapper;
import com.mall.user.mapper.SalePublishSkuMapper;
import com.mall.user.mapper.SysFileAssetMapper;
import com.mall.user.mapper.UsrBrowseHistoryMapper;
import com.mall.user.mapper.UsrCommentMapper;
import com.mall.user.mapper.UsrProductArrivalNoticeMapper;
import com.mall.user.mapper.UsrUserFavoriteMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserProductServiceImplTest {

    @Mock
    private PrdCategoryMapper categoryMapper;

    @Mock
    private SysFileAssetMapper fileAssetMapper;

    @Mock
    private PrdProductMapper productMapper;

    @Mock
    private PrdSkuMapper skuMapper;

    @Mock
    private SalePublishPeriodMapper periodMapper;

    @Mock
    private SalePublishSkuMapper publishSkuMapper;

    @Mock
    private SalePublishProductItemMapper publishProductItemMapper;

    @Mock
    private SaleActivityPublishItemMapper activityPublishItemMapper;

    @Mock
    private UsrUserFavoriteMapper favoriteMapper;

    @Mock
    private UsrBrowseHistoryMapper browseHistoryMapper;

    @Mock
    private UsrProductArrivalNoticeMapper arrivalNoticeMapper;

    @Mock
    private UsrCommentMapper commentMapper;

    @Mock
    private OrdOrderItemMapper orderItemMapper;

    @Mock
    private OrdOrderMapper orderMapper;

    @Mock
    private UserConvert userConvert;

    @InjectMocks
    private UserProductServiceImpl userProductService;

    @Test
    void pageCategories_onlyReturnCategoriesWithOnlineProducts() {
        final UserProductQueryVO query = new UserProductQueryVO();
        query.setCityId(440100L);
        final PrdCategory category = category();
        final CategoryDTO categoryDTO = new CategoryDTO();
        categoryDTO.setId(750001L);
        categoryDTO.setCategoryName("水果鲜食");
        final SysFileAsset icon = new SysFileAsset();
        icon.setBizNo("FRONT_FRUIT");
        icon.setFileUrl("/static/user-home/shop-home.jpg");

        when(publishProductItemMapper.selectList(any())).thenReturn(List.of(publishItem()));
        when(categoryMapper.selectList(any())).thenReturn(List.of(category));
        when(fileAssetMapper.selectList(any())).thenReturn(List.of(icon));
        when(userConvert.toCategoryDTO(category)).thenReturn(categoryDTO);

        final PageResult<CategoryDTO> result = userProductService.pageCategories(null, query);

        assertEquals(1L, result.getTotal());
        assertEquals("/static/user-home/shop-home.jpg", result.getList().get(0).getImageUrl());
    }

    @Test
    void pageProducts_filtersBeforePagingAndReturnsProducts() {
        final UserProductQueryVO query = new UserProductQueryVO();
        query.setCityId(440100L);
        query.setCategoryId(750001L);
        query.setSortField("price");
        query.setSortOrder("asc");
        final Page<SalePublishProductItem> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(publishItem()));

        when(publishProductItemMapper.selectPage(any(), any())).thenReturn(page);

        final PageResult<UserProductCardDTO> result = userProductService.pageProducts(null, query);

        assertEquals(1L, result.getTotal());
        assertEquals("赣南脐橙", result.getList().get(0).getProductName());
        assertEquals(8L, result.getList().get(0).getAvailableQty());
    }

    @Test
    void pageProducts_mergeSkuReturnsOneProductWithAggregatedStock() {
        final UserProductQueryVO query = new UserProductQueryVO();
        query.setCityId(440100L);
        query.setMergeSku(true);
        query.setSortField("price");
        query.setSortOrder("asc");
        final SalePublishProductItem first = publishItem();
        final SalePublishProductItem second = publishItem();
        second.setId(816002L);
        second.setPublishSkuId(815002L);
        second.setSkuId(814002L);
        second.setSkuName("5斤装");
        second.setSalePrice(new BigDecimal("29.90"));
        second.setMinSalePrice(new BigDecimal("29.90"));
        second.setMaxSalePrice(new BigDecimal("29.90"));
        second.setPlannedStockQty(20L);
        second.setSoldQty(2L);
        second.setLockedQty(3L);
        second.setAvailableQty(15L);

        when(publishProductItemMapper.selectList(any())).thenReturn(List.of(first, second));

        final PageResult<UserProductCardDTO> result = userProductService.pageProducts(null, query);

        assertEquals(1L, result.getTotal());
        assertEquals(2L, result.getList().get(0).getSkuCount());
        assertEquals(2L, result.getList().get(0).getAvailableSkuCount());
        assertEquals(23L, result.getList().get(0).getAvailableQty());
        assertEquals(new BigDecimal("19.90"), result.getList().get(0).getMinSalePrice());
        assertEquals(new BigDecimal("29.90"), result.getList().get(0).getMaxSalePrice());
    }

    @Test
    void getProductDetail_returnsMultipleSkus() {
        final UserProductQueryVO query = new UserProductQueryVO();
        query.setCityId(440100L);
        final PrdProduct product = product();
        final ProductDTO productDTO = new ProductDTO();
        productDTO.setId(813001L);
        productDTO.setProductName("赣南脐橙");
        when(productMapper.selectById(813001L)).thenReturn(product);
        when(publishProductItemMapper.selectList(any())).thenReturn(List.of(publishItem()));
        when(skuMapper.selectById(814001L)).thenReturn(sku());
        when(favoriteMapper.selectCount(any())).thenReturn(1L);
        when(commentMapper.selectCount(any())).thenReturn(2L);
        when(userConvert.toProductDTO(product)).thenReturn(productDTO);

        final UserProductDetailDTO result = userProductService.getProductDetail(813001L, 740001L, query);

        assertEquals(1L, result.getFavoriteFlag());
        assertEquals(1, result.getSkus().size());
    }

    @Test
    void getReviewStats_calculatesRecentStats() {
        final UserProductQueryVO query = new UserProductQueryVO();
        query.setCityId(440100L);
        query.setStationId(720001L);
        final UsrComment good = comment(5L, "很新鲜，提货方便");
        good.setImageJson("[\"/static/user-home/shop-detail.jpg\"]");
        final UsrComment normal = comment(3L, "价格划算");
        final UsrComment packaging = comment(5L, "包装完整，分量足");
        when(commentMapper.selectList(any())).thenReturn(List.of(good, normal, packaging));
        when(orderItemMapper.sumRecentSoldQty(any(), any(), any(), any())).thenReturn(12L);
        when(orderItemMapper.countRecentRepurchaseUsers(any(), any(), any(), any())).thenReturn(3L);

        final UserProductReviewStatsDTO result = userProductService.getReviewStats(813001L, null, query);

        assertEquals(3L, result.getCommentCount());
        assertEquals(new BigDecimal("66.7"), result.getGoodRatePercent());
        assertEquals(1L, result.getImageReviewCount());
        assertEquals(12L, result.getRecentSoldQty());
        assertEquals(3L, result.getRecentRepurchaseUserCount());
        assertEquals(4, result.getTags().size());
    }

    @Test
    void pagePurchaseRecords_masksUserNameAndReturnsRecords() {
        final UserProductQueryVO query = new UserProductQueryVO();
        query.setCityId(440100L);
        query.setStationId(720001L);
        query.setPageNum(1L);
        query.setPageSize(3L);
        final UserProductPurchaseRecordDTO record = new UserProductPurchaseRecordDTO();
        record.setUserName("张三丰");
        record.setProductName("赣南脐橙");
        record.setSkuName("3斤装");
        record.setQty(2L);
        when(orderItemMapper.countPurchaseRecords(813001L, 440100L, 720001L)).thenReturn(1L);
        when(orderItemMapper.listPurchaseRecords(813001L, 440100L, 720001L, 0L, 3L)).thenReturn(List.of(record));

        final PageResult<UserProductPurchaseRecordDTO> result =
                userProductService.pagePurchaseRecords(813001L, null, query);

        assertEquals(1L, result.getTotal());
        assertEquals("张*丰", result.getList().get(0).getUserName());
        assertEquals("赣南脐橙", result.getList().get(0).getProductName());
        assertEquals("3斤装", result.getList().get(0).getSkuName());
        assertEquals(2L, result.getList().get(0).getQty());
    }

    @Test
    void getProductDetail_notFound_throwNotFound() {
        when(productMapper.selectById(999999L)).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> userProductService.getProductDetail(999999L, null, new UserProductQueryVO()));
    }

    private SalePublishPeriod onlinePeriod() {
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(810900L);
        period.setCityId(440100L);
        period.setDeliveryDate(LocalDate.now().plusDays(1L));
        period.setSaleStartTime(LocalDateTime.now().minusHours(1L));
        period.setActualCutoffTime(LocalDateTime.now().plusHours(1L));
        period.setStatus(20L);
        return period;
    }

    private SalePublishSku publishSku() {
        final SalePublishSku publishSku = new SalePublishSku();
        publishSku.setId(815001L);
        publishSku.setPeriodId(810900L);
        publishSku.setProductId(813001L);
        publishSku.setSkuId(814001L);
        publishSku.setSalePrice(new BigDecimal("19.90"));
        publishSku.setPlannedStockQty(10L);
        publishSku.setSoldQty(1L);
        publishSku.setLockedQty(1L);
        publishSku.setLimitQty(3L);
        publishSku.setMinBuyQty(1L);
        publishSku.setStatus(1L);
        return publishSku;
    }

    private SalePublishProductItem publishItem() {
        final SalePublishProductItem item = new SalePublishProductItem();
        item.setId(816001L);
        item.setPeriodId(810900L);
        item.setPublishSkuId(815001L);
        item.setCityId(440100L);
        item.setStationId(720001L);
        item.setProductId(813001L);
        item.setSkuId(814001L);
        item.setSupplierId(710001L);
        item.setProductName("赣南脐橙");
        item.setSkuName("3斤装");
        item.setFrontCategoryId(750001L);
        item.setRootCategoryId(750001L);
        item.setMainImageUrl("/static/user-home/shop-home.jpg");
        item.setSalePrice(new BigDecimal("19.90"));
        item.setMinSalePrice(new BigDecimal("19.90"));
        item.setMaxSalePrice(new BigDecimal("19.90"));
        item.setPlannedStockQty(10L);
        item.setSoldQty(1L);
        item.setLockedQty(1L);
        item.setAvailableQty(8L);
        item.setSkuCount(1L);
        item.setAvailableSkuCount(1L);
        item.setRepresentativeFlag(1L);
        item.setDeliveryDate(LocalDate.now().plusDays(1L));
        item.setSaleStartTime(LocalDateTime.now().minusHours(1L));
        item.setSaleEndTime(LocalDateTime.now().plusHours(1L));
        item.setActualCutoffTime(LocalDateTime.now().plusHours(1L));
        item.setStatus(1L);
        return item;
    }

    private PrdProduct product() {
        final PrdProduct product = new PrdProduct();
        product.setId(813001L);
        product.setProductName("赣南脐橙");
        product.setFrontCategoryId(750001L);
        product.setMainImageUrl("/static/user-home/shop-home.jpg");
        product.setAuditStatus(20L);
        product.setSaleStatus(1L);
        return product;
    }

    private PrdSku sku() {
        final PrdSku sku = new PrdSku();
        sku.setId(814001L);
        sku.setSkuName("3斤装");
        sku.setSaleSpecText("3斤装/份");
        sku.setBaseUnit("份");
        sku.setStatus(1L);
        return sku;
    }

    private PrdCategory category() {
        final PrdCategory category = new PrdCategory();
        category.setId(750001L);
        category.setCategoryCode("FRONT_FRUIT");
        category.setCategoryName("水果鲜食");
        category.setSortNo(10L);
        return category;
    }

    private UsrComment comment(final Long score, final String content) {
        final UsrComment comment = new UsrComment();
        comment.setScore(score);
        comment.setContent(content);
        comment.setStatus(1L);
        return comment;
    }
}
