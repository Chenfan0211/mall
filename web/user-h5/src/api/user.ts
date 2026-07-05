import { buildUserApiRequestUrl, getToken, request } from '@/utils/request';

export interface PageResult<T> {
    total: number;
    list: T[];
}

export interface HomeSummary {
    userId: number;
    cityId?: number;
    stationId?: number;
    onlineProductCount: number;
    cartItemCount: number;
    waitPayOrderCount: number;
    waitPickupOrderCount: number;
    unreadMessageCount: number;
}

export interface UserStationDTO {
    id: number;
    stationNo: string;
    stationName: string;
    cityId: number;
    address: string;
    contactName: string;
    contactMobile: string;
    businessHours: string;
    status: number;
}

export interface UserCategoryDTO {
    id: number;
    categoryName: string;
    categoryCode?: string;
    imageUrl?: string;
    parentId?: number;
    level?: number;
    sortNo?: number;
    status: number;
    children?: UserCategoryDTO[];
}

export interface UserHomeCategoryAssetDTO {
    categoryId: number;
    categoryCode?: string;
    categoryName: string;
    imageUrl?: string;
    sortNo?: number;
}

export interface UserHomeBannerDTO {
    code: string;
    title: string;
    subTitle?: string;
    description?: string;
    imageUrl?: string;
    linkUrl?: string;
    activityCode?: string;
    sortNo?: number;
}

export interface UserHomePromoDTO {
    code: string;
    title: string;
    actionText?: string;
    imageUrl?: string;
    linkUrl?: string;
    activityCode?: string;
    sortNo?: number;
}

export interface UserHomeAssetDTO {
    categories: UserHomeCategoryAssetDTO[];
    banners: UserHomeBannerDTO[];
    promos: UserHomePromoDTO[];
}

export interface UserProductCardDTO {
    publishSkuId: number;
    periodId: number;
    productId: number;
    skuId: number;
    productName: string;
    skuName: string;
    mainImageUrl?: string;
    saleSpecText?: string;
    salePrice: string;
    limitQty: number;
    minBuyQty: number;
    plannedStockQty: number;
    soldQty: number;
    lockedQty: number;
    availableQty: number;
    skuCount?: number;
    availableSkuCount?: number;
    minSalePrice?: string | number;
    maxSalePrice?: string | number;
    deliveryDate?: string;
    saleEndTime?: string;
    favoriteTime?: string;
    browseTime?: string;
    noticeTime?: string;
    noticeId?: number;
}

export interface UserProductSkuDTO {
    publishSkuId: number;
    periodId: number;
    skuId: number;
    skuName: string;
    saleSpecText?: string;
    baseUnit?: string;
    salePrice: string;
    limitQty: number;
    minBuyQty: number;
    availableQty: number;
    deliveryDate?: string;
}

export interface UserProductDetailDTO {
    product?: {
        id: number;
        productNo: string;
        productName: string;
        mainImageUrl?: string;
        imageJson?: string;
        auditStatus: number;
        saleStatus: number;
    };
    skus: UserProductSkuDTO[];
    favoriteFlag: number;
    arrivalNoticeFlag?: number;
    commentCount: number;
}

export interface UserProductReviewTagDTO {
    label: string;
    count: number;
}

export interface UserProductReviewStatsDTO {
    commentCount: number;
    goodRatePercent: string | number;
    imageReviewCount: number;
    recentSoldQty: number;
    recentRepurchaseUserCount: number;
    tags: UserProductReviewTagDTO[];
}

export interface UserProductPurchaseRecordDTO {
    userName: string;
    productName: string;
    skuName: string;
    qty: number;
    createTime?: string;
}

export interface UserCommentDTO {
    id: number;
    commentNo: string;
    userId: number;
    productId: number;
    skuId: number;
    stationId: number;
    score: number;
    content: string;
    imageJson?: string;
    status: number;
    createTime?: string;
}

export interface UserCartItemDTO {
    id: number;
    userId: number;
    cityId: number;
    stationId: number;
    periodId: number;
    productId: number;
    skuId: number;
    productName: string;
    skuName: string;
    mainImageUrl?: string;
    salePrice: string;
    qty: number;
    selectedFlag: number;
    validStatus: number;
    updateTime?: string;
}

export interface UserOrderDTO {
    id: number;
    orderNo: string;
    stationId: number;
    pickupName?: string;
    tradeStatus: number;
    payStatus: number;
    fulfillStatus: number;
    totalAmount?: string;
    payAmount?: string;
    createTime?: string;
}

export interface UserOrderItemDTO {
    id: number;
    orderId: number;
    orderNo: string;
    orderItemNo: string;
    productName: string;
    skuName: string;
    mainImageUrl?: string;
    salePrice: string;
    qty: number;
    pickedQty: number;
    refundedQty: number;
    itemAmount: string;
    fulfillStatus: number;
    afterSaleStatus: number;
    expectedPickupDate?: string;
}

export interface UserTrackDTO {
    id: number;
    status: number;
    title: string;
    content: string;
    createTime?: string;
}

export interface UserPaymentTradeDTO {
    id: number;
    paymentNo: string;
    orderId: number;
    payAmount: string;
    payChannel: number;
    tradeStatus: number;
}

export interface UserMessageDTO {
    id: number;
    msgNo: string;
    title: string;
    bizType: string;
    bizNo: string;
    readStatus: number;
    sendStatus: number;
    createTime?: string;
}

export interface UserAfterSaleDTO {
    id: number;
    afterSaleNo: string;
    orderId: number;
    orderNo: string;
    userId: number;
    cityId: number;
    stationId: number;
    afterSaleType: number;
    status: number;
    applyReason?: string;
    refundAmount: string;
    responsibilityType: number;
    createTime?: string;
}

export interface UserAfterSaleItemDTO {
    id: number;
    afterSaleId: number;
    orderItemId: number;
    skuId: number;
    supplierId: number;
    productName?: string;
    skuName?: string;
    mainImageUrl?: string;
    applyQty: number;
    approvedQty: number;
    refundAmount: string;
}

export interface UserReturnRecordDTO {
    id: number;
    returnNo: string;
    afterSaleId: number;
    orderItemId: number;
    skuId: number;
    stationId: number;
    warehouseId: number;
    returnQty: number;
    returnStatus: number;
    proofFileJson?: string;
    createTime?: string;
}

export interface UserPickupPersonDTO {
    id: number;
    userId: number;
    pickupName: string;
    pickupMobile: string;
    defaultFlag: number;
    status: number;
    createTime?: string;
}

export interface UserStationApplyDTO {
    id: number;
    applyNo: string;
    userId: number;
    cityId: number;
    stationId?: number;
    applyType: number;
    contactName: string;
    contactMobile: string;
    storeName: string;
    storeAddress: string;
    applyReason?: string;
    status: number;
    rejectReason?: string;
    auditTime?: string;
    createTime?: string;
}

export interface UserAccountSecurityDTO {
    userId: number;
    nickname?: string;
    mobile?: string;
    uncompletedOrderCount: number;
    processingAfterSaleCount: number;
    canCancel: boolean;
    blockReason?: string;
}

export interface UserFileAssetDTO {
    fileAssetId: number;
    fileNo: string;
    fileName: string;
    fileUrl: string;
    fileSize: number;
    fileType: string;
}

type QueryValue = string | number | boolean | undefined;
type PayloadValue = string | string[] | number | number[] | boolean | undefined;
type ApiOptions = {
    silent?: boolean;
};

type UploadImageOptions = {
    filePath: string;
    userId: number;
    bizType: 'USER_REVIEW_IMAGE' | 'USER_AFTERSALE_PROOF';
    bizNo?: string | number;
};

function buildSearch(query: Record<string, QueryValue>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return search.toString();
}

export function getHomeSummary(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<HomeSummary>(`/user/home/summary?${buildSearch(query)}`, options);
}

export function getHomeAssets(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<UserHomeAssetDTO>(`/user/home/assets?${buildSearch(query)}`, options);
}

export function pageStations(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserStationDTO>>(`/user/stations?${buildSearch(query)}`, options);
}

export function pageCategories(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserCategoryDTO>>(`/user/products/categories?${buildSearch(query)}`, options);
}

export function pageProducts(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserProductCardDTO>>(`/user/products?${buildSearch(query)}`, options);
}

export function pageActivityProducts(activityCode: string, query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserProductCardDTO>>(
        `/user/activities/${encodeURIComponent(activityCode)}/products?${buildSearch(query)}`,
        options
    );
}

export function getProductDetail(id: number, query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<UserProductDetailDTO>(`/user/products/${id}?${buildSearch(query)}`, options);
}

export function getProductReviewStats(id: number, query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<UserProductReviewStatsDTO>(`/user/products/${id}/review-stats?${buildSearch(query)}`, options);
}

export function pageProductPurchaseRecords(id: number, query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserProductPurchaseRecordDTO>>(
        `/user/products/${id}/purchase-records?${buildSearch(query)}`,
        options
    );
}

export function pageComments(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserCommentDTO>>(`/user/products/comments?${buildSearch(query)}`, options);
}

export function submitComment(payload: Record<string, PayloadValue>) {
    return request<UserCommentDTO>('/user/products/comments', {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function uploadUserImage(options: UploadImageOptions) {
    return new Promise<UserFileAssetDTO>((resolve, reject) => {
        const token = getToken();
        uni.uploadFile({
            url: buildUserApiRequestUrl('/user/files/images'),
            filePath: options.filePath,
            name: 'file',
            formData: {
                userId: String(options.userId),
                bizType: options.bizType,
                ...(options.bizNo !== undefined ? { bizNo: String(options.bizNo) } : {})
            },
            header: {
                ...(token ? { Authorization: `Bearer ${token}` } : {})
            },
            success(response) {
                try {
                    const result = JSON.parse(response.data || '{}') as {
                        code?: string | number;
                        message?: string;
                        data?: UserFileAssetDTO;
                    };
                    if (response.statusCode < 200 || response.statusCode >= 300) {
                        reject(new Error(result.message || `HTTP ${response.statusCode}`));
                        return;
                    }
                    if (String(result.code) !== '0' || !result.data) {
                        reject(new Error(result.message || '图片上传失败'));
                        return;
                    }
                    resolve(result.data);
                } catch {
                    reject(new Error('图片上传返回格式错误'));
                }
            },
            fail(error) {
                reject(error);
            }
        });
    });
}

export function pageFavorites(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserProductCardDTO>>(`/user/favorites?${buildSearch(query)}`, options);
}

export function favoriteProduct(payload: Record<string, PayloadValue>) {
    return request<boolean>('/user/favorites', {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function deleteFavorite(productId: number, query: Record<string, QueryValue>) {
    return request<boolean>(`/user/favorites/${productId}?${buildSearch(query)}`, {
        method: 'DELETE'
    });
}

export function pageBrowseHistory(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserProductCardDTO>>(`/user/browse-history?${buildSearch(query)}`, options);
}

export function clearBrowseHistory(query: Record<string, QueryValue>) {
    return request<boolean>(`/user/browse-history?${buildSearch(query)}`, {
        method: 'DELETE'
    });
}

export function deleteBrowseHistory(productId: number, query: Record<string, QueryValue>) {
    return request<boolean>(`/user/browse-history/${productId}?${buildSearch(query)}`, {
        method: 'DELETE'
    });
}

export function pageProductNotices(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserProductCardDTO>>(`/user/product-notices?${buildSearch(query)}`, options);
}

export function subscribeArrivalNotice(productId: number, payload: Record<string, PayloadValue>) {
    return request<boolean>(`/user/products/${productId}/arrival-notices`, {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function deleteProductNotice(noticeId: number, query: Record<string, QueryValue>) {
    return request<boolean>(`/user/product-notices/${noticeId}?${buildSearch(query)}`, {
        method: 'DELETE'
    });
}

export function pageReceivers(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserPickupPersonDTO>>(`/user/receivers?${buildSearch(query)}`, options);
}

export function createReceiver(payload: Record<string, PayloadValue>) {
    return request<UserPickupPersonDTO>('/user/receivers', {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function updateReceiverApi(id: number, payload: Record<string, PayloadValue>) {
    return request<UserPickupPersonDTO>(`/user/receivers/${id}`, {
        method: 'PUT',
        body: JSON.stringify(payload)
    });
}

export function deleteReceiverApi(id: number, query: Record<string, QueryValue>) {
    return request<boolean>(`/user/receivers/${id}?${buildSearch(query)}`, {
        method: 'DELETE'
    });
}

export function setDefaultReceiverApi(id: number, payload: Record<string, PayloadValue>) {
    return request<boolean>(`/user/receivers/${id}/default`, {
        method: 'PUT',
        body: JSON.stringify(payload)
    });
}

export function pageStationApplies(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserStationApplyDTO>>(`/user/station-applies?${buildSearch(query)}`, options);
}

export function getLatestStationApply(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<UserStationApplyDTO | null>(`/user/station-applies/latest?${buildSearch(query)}`, options);
}

export function submitStationApply(payload: Record<string, PayloadValue>) {
    return request<UserStationApplyDTO>('/user/station-applies', {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function getAccountSecuritySummary(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<UserAccountSecurityDTO>(`/user/account/security-summary?${buildSearch(query)}`, options);
}

export function cancelAccount(payload: Record<string, PayloadValue>) {
    return request<boolean>('/user/account/cancel', {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function pageCartItems(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserCartItemDTO>>(`/user/cart/items?${buildSearch(query)}`, options);
}

export function addCartItem(payload: Record<string, PayloadValue>) {
    return request<UserCartItemDTO>('/user/cart/items', {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function updateCartItem(id: number, payload: Record<string, PayloadValue>) {
    return request<UserCartItemDTO>(`/user/cart/items/${id}`, {
        method: 'PUT',
        body: JSON.stringify(payload)
    });
}

export function deleteCartItem(id: number, query: Record<string, QueryValue>) {
    return request<boolean>(`/user/cart/items/${id}?${buildSearch(query)}`, {
        method: 'DELETE'
    });
}

export function selectCartItems(payload: Record<string, PayloadValue>) {
    return request<boolean>('/user/cart/items/select', {
        method: 'PUT',
        body: JSON.stringify(payload)
    });
}

export function pageOrders(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserOrderDTO>>(`/user/orders?${buildSearch(query)}`, options);
}

export function submitOrder(payload: Record<string, PayloadValue>) {
    return request<UserOrderDTO>('/user/orders', {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function pageOrderItems(query: Record<string, QueryValue>) {
    return request<PageResult<UserOrderItemDTO>>(`/user/orders/items?${buildSearch(query)}`);
}

export function listFulfillmentTracks(id: number, query: Record<string, QueryValue>) {
    return request<UserTrackDTO[]>(`/user/orders/${id}/tracks?${buildSearch(query)}`);
}

export function createPaymentTrade(id: number, payload: Record<string, PayloadValue>) {
    return request<UserPaymentTradeDTO>(`/user/orders/${id}/payments`, {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function cancelOrder(id: number, payload: Record<string, PayloadValue>) {
    return request<boolean>(`/user/orders/${id}/cancel`, {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function confirmOrderReceipt(id: number, payload: Record<string, PayloadValue>) {
    return request<boolean>(`/user/orders/${id}/receipt`, {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function reorder(id: number, payload: Record<string, PayloadValue>) {
    return request<boolean>(`/user/orders/${id}/reorder`, {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function pageAfterSales(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserAfterSaleDTO>>(`/user/after-sales?${buildSearch(query)}`, options);
}

export function applyAfterSale(payload: Record<string, PayloadValue>) {
    return request<UserAfterSaleDTO>('/user/after-sales', {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function getAfterSale(id: number, query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<UserAfterSaleDTO>(`/user/after-sales/${id}?${buildSearch(query)}`, options);
}

export function listAfterSaleItems(id: number, query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<UserAfterSaleItemDTO[]>(`/user/after-sales/${id}/items?${buildSearch(query)}`, options);
}

export function listReturnRecords(id: number, query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<UserReturnRecordDTO[]>(`/user/after-sales/${id}/returns?${buildSearch(query)}`, options);
}

export function cancelAfterSale(id: number, payload: Record<string, PayloadValue>) {
    return request<boolean>(`/user/after-sales/${id}/cancel`, {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}

export function pageMessages(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserMessageDTO>>(`/user/messages?${buildSearch(query)}`, options);
}

export function markMessageReadApi(id: number, payload: Record<string, PayloadValue>) {
    return request<boolean>(`/user/messages/${id}/read`, {
        method: 'PUT',
        body: JSON.stringify(payload)
    });
}

export function markAllMessagesReadApi(payload: Record<string, PayloadValue>) {
    return request<boolean>('/user/messages/read-all', {
        method: 'PUT',
        body: JSON.stringify(payload)
    });
}
