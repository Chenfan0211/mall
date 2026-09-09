import { request } from '@/utils/request';
import { buildAuthRequestUrl } from '@/utils/api-url.mjs';
import { buildSandboxConfirmPayload, buildWechatLoginPayload } from '@/utils/user-api-payloads.mjs';

export interface UserLoginPayload {
    username: string;
    password: string;
    portalCode: string;
}

export interface UserLoginResult {
    accessToken?: string;
    refreshToken?: string;
    token?: string;
    expiresIn?: number;
    account?: {
        id?: number;
        username?: string;
        mobile?: string;
        loginPortalCode?: string;
        subjectType?: number;
        subjectId?: number;
    };
}

export function wechatLogin(code: string) {
    return request<UserLoginResult>('/auth/wechat-login', {
        method: 'POST',
        body: buildWechatLoginPayload(code, `wechat-${Date.now()}-${Math.random().toString(36).slice(2)}`)
    });
}

export function passwordLogin(payload: UserLoginPayload): Promise<UserLoginResult> {
    const rawBase = String(import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/+$/, '');
    return new Promise((resolve, reject) => {
        uni.request({
            url: buildAuthRequestUrl(rawBase, '/auth/password-login'),
            method: 'POST',
            data: payload,
            header: { 'Content-Type': 'application/json' },
            success(response) {
                const result = response.data as { code?: string | number; message?: string; data?: UserLoginResult };
                if (response.statusCode < 200 || response.statusCode >= 300 || !result || String(result.code) !== '0') {
                    reject(new Error(result?.message || `HTTP ${response.statusCode}`));
                    return;
                }
                resolve(result.data || {});
            },
            fail(error) {
                reject(error);
            }
        });
    });
}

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
    marketPrice?: string;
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
        supplierName?: string;
        originPlace?: string;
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
    inventoryLockStatus: number;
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
    environmentMode: 'SANDBOX' | 'PROD';
}

export interface WechatPrepayDTO {
    payNo: string;
    prepayId: string;
    appId: string;
    timeStamp: string;
    nonceStr: string;
    packageValue: string;
    signType: string;
    paySign: string;
    payAmount: string;
    channelMode?: string;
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

interface UserFileUploadTicketDTO {
    fileNo: string;
    uploadUrl: string;
    formData: Record<string, string>;
    expiresAt: string;
}

type QueryValue = string | number | boolean | undefined;
type PayloadValue = string | string[] | number | number[] | boolean | undefined;
type ApiOptions = {
    silent?: boolean;
};

type UploadImageOptions = {
    filePath: string;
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

type RequestPayload = Record<string, PayloadValue>;

function post<T>(url: string, payload?: RequestPayload, options: ApiOptions = {}) {
    return request<T>(url, { method: 'POST', body: payload, ...options });
}

function put<T>(url: string, payload?: RequestPayload, options: ApiOptions = {}) {
    return request<T>(url, { method: 'PUT', body: payload, ...options });
}

function del<T>(url: string, payload?: RequestPayload, options: ApiOptions = {}) {
    return request<T>(url, { method: 'DELETE', body: payload, ...options });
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

export function getHotKeywords(query: Record<string, QueryValue> = {}, options: ApiOptions = {}) {
    return request<string[]>(`/user/products/hot-keywords?${buildSearch(query)}`, options);
}

export interface UserProfileDTO {
    userId: number;
    nickname?: string;
    avatarUrl?: string;
    mobile?: string;
    memberLevel?: number;
    memberLevelName?: string;
}

export function getUserProfile(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<UserProfileDTO>(`/user/profile?${buildSearch(query)}`, options);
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
    return post<UserCommentDTO>('/user/products/comments', payload);
}

export function uploadUserImage(options: UploadImageOptions) {
    const getFileSize = () => new Promise<number>((resolve, reject) => {
        uni.getFileInfo({
            filePath: options.filePath,
            success: (result) => resolve(result.size),
            fail: reject
        });
    });
    const getImageType = () => new Promise<string>((resolve, reject) => {
        uni.getImageInfo({
            src: options.filePath,
            success: (result) => resolve(String(result.type || '').toLowerCase()),
            fail: reject
        });
    });
    const uploadToObjectStorage = (ticket: UserFileUploadTicketDTO) => new Promise<void>((resolve, reject) => {
        uni.uploadFile({
            url: ticket.uploadUrl,
            filePath: options.filePath,
            name: 'file',
            formData: ticket.formData,
            success(response) {
                if (response.statusCode < 200 || response.statusCode >= 300) {
                    reject(new Error(`对象存储上传失败：HTTP ${response.statusCode}`));
                    return;
                }
                resolve();
            },
            fail(error) {
                reject(error);
            }
        });
    });

    const idempotentKey = `upload-${Date.now()}-${Math.random().toString(36).slice(2)}`;
    return Promise.all([getFileSize(), getImageType()])
        .then(([fileSize, detectedType]) => {
            const extension = detectedType === 'jpeg' ? 'jpg' : detectedType;
            if (!['jpg', 'png', 'webp'].includes(extension)) {
                throw new Error('仅支持 JPG、PNG、WEBP 图片');
            }
            const originalName = options.filePath.split(/[\\/]/).pop()?.split('?')[0] || '';
            const fileName = /\.(?:jpe?g|png|webp)$/i.test(originalName) ? originalName : `image.${extension}`;
            const contentType = extension === 'jpg' ? 'image/jpeg' : `image/${extension}`;
            return post<UserFileUploadTicketDTO>('/user/files/images/presign', {
                fileName,
                fileSize,
                contentType,
                bizType: options.bizType,
                ...(options.bizNo !== undefined ? { bizNo: String(options.bizNo) } : {}),
                idempotentKey
            });
        })
        .then((ticket) => uploadToObjectStorage(ticket).then(() => ticket))
        .then((ticket) => post<UserFileAssetDTO>(`/user/files/${ticket.fileNo}/complete`, {
            idempotentKey: `complete-${idempotentKey}`
        }));
}

export function pageFavorites(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserProductCardDTO>>(`/user/favorites?${buildSearch(query)}`, options);
}

export function favoriteProduct(payload: Record<string, PayloadValue>) {
    return post<boolean>('/user/favorites', payload);
}

export function deleteFavorite(productId: number, query: Record<string, QueryValue>) {
    return del<boolean>(`/user/favorites/${productId}?${buildSearch(query)}`);
}

export function pageBrowseHistory(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserProductCardDTO>>(`/user/browse-history?${buildSearch(query)}`, options);
}

export function clearBrowseHistory(query: Record<string, QueryValue>) {
    return del<boolean>(`/user/browse-history?${buildSearch(query)}`);
}

export function deleteBrowseHistory(productId: number, query: Record<string, QueryValue>) {
    return del<boolean>(`/user/browse-history/${productId}?${buildSearch(query)}`);
}

export function pageProductNotices(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserProductCardDTO>>(`/user/product-notices?${buildSearch(query)}`, options);
}

export function subscribeArrivalNotice(productId: number, payload: Record<string, PayloadValue>) {
    return post<boolean>(`/user/products/${productId}/arrival-notices`, payload);
}

export function deleteProductNotice(noticeId: number, query: Record<string, QueryValue>) {
    return del<boolean>(`/user/product-notices/${noticeId}?${buildSearch(query)}`);
}

export function pageReceivers(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserPickupPersonDTO>>(`/user/receivers?${buildSearch(query)}`, options);
}

export function createReceiver(payload: Record<string, PayloadValue>) {
    return post<UserPickupPersonDTO>('/user/receivers', payload);
}

export function updateReceiverApi(id: number, payload: Record<string, PayloadValue>) {
    return put<UserPickupPersonDTO>(`/user/receivers/${id}`, payload);
}

export function deleteReceiverApi(id: number, query: Record<string, QueryValue>) {
    return del<boolean>(`/user/receivers/${id}?${buildSearch(query)}`);
}

export function setDefaultReceiverApi(id: number, payload: Record<string, PayloadValue>) {
    return put<boolean>(`/user/receivers/${id}/default`, payload);
}

export function pageStationApplies(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserStationApplyDTO>>(`/user/station-applies?${buildSearch(query)}`, options);
}

export function getLatestStationApply(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<UserStationApplyDTO | null>(`/user/station-applies/latest?${buildSearch(query)}`, options);
}

export function submitStationApply(payload: Record<string, PayloadValue>) {
    return post<UserStationApplyDTO>('/user/station-applies', payload);
}

export function getAccountSecuritySummary(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<UserAccountSecurityDTO>(`/user/account/security-summary?${buildSearch(query)}`, options);
}

export function cancelAccount(payload: Record<string, PayloadValue>) {
    return post<boolean>('/user/account/cancel', payload);
}

export function pageCartItems(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserCartItemDTO>>(`/user/cart/items?${buildSearch(query)}`, options);
}

export function addCartItem(payload: Record<string, PayloadValue>) {
    return post<UserCartItemDTO>('/user/cart/items', payload);
}

export function updateCartItem(id: number, payload: Record<string, PayloadValue>) {
    return put<UserCartItemDTO>(`/user/cart/items/${id}`, payload);
}

export function deleteCartItem(id: number, query: Record<string, QueryValue>) {
    return del<boolean>(`/user/cart/items/${id}?${buildSearch(query)}`);
}

export function selectCartItems(payload: Record<string, PayloadValue>) {
    return put<boolean>('/user/cart/items/select', payload);
}

export function pageOrders(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserOrderDTO>>(`/user/orders?${buildSearch(query)}`, options);
}

export function getOrder(id: number, options: ApiOptions = {}) {
    return request<UserOrderDTO>(`/user/orders/${id}`, options);
}

export function submitOrder(payload: Record<string, PayloadValue>) {
    return post<UserOrderDTO>('/user/orders', payload);
}

export function pageOrderItems(query: Record<string, QueryValue>) {
    return request<PageResult<UserOrderItemDTO>>(`/user/orders/items?${buildSearch(query)}`);
}

export function listFulfillmentTracks(id: number, query: Record<string, QueryValue>) {
    return request<UserTrackDTO[]>(`/user/orders/${id}/tracks?${buildSearch(query)}`);
}

export function createWechatPrepay(orderId: number, idempotentKey: string) {
    return post<WechatPrepayDTO>(`/user/orders/${orderId}/payments`, { idempotentKey });
}

export function confirmSandboxPayment(orderId: number, payNo: string, idempotentKey: string) {
    return post<UserPaymentTradeDTO>(
        `/user/orders/${orderId}/payments/${encodeURIComponent(payNo)}/sandbox-confirm`,
        buildSandboxConfirmPayload(idempotentKey)
    );
}

export function queryWechatPaymentTrade(orderId: number, payNo: string, options: ApiOptions = {}) {
    return request<UserPaymentTradeDTO>(
        `/user/orders/${orderId}/payments/${encodeURIComponent(payNo)}`, options);
}

export function cancelOrder(id: number, payload: Record<string, PayloadValue>) {
    return post<boolean>(`/user/orders/${id}/cancel`, payload);
}

export function confirmOrderReceipt(orderId: number, orderItemId: number, payload: Record<string, PayloadValue>) {
    return post<boolean>(`/user/orders/${orderId}/items/${orderItemId}/receipt`, payload);
}

export function reorder(id: number, payload: Record<string, PayloadValue>) {
    return post<boolean>(`/user/orders/${id}/reorder`, payload);
}

export function pageAfterSales(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserAfterSaleDTO>>(`/user/after-sales?${buildSearch(query)}`, options);
}

export function applyAfterSale(payload: Record<string, PayloadValue>) {
    return post<UserAfterSaleDTO>('/user/after-sales', payload);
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
    return post<boolean>(`/user/after-sales/${id}/cancel`, payload);
}

export function pageMessages(query: Record<string, QueryValue>, options: ApiOptions = {}) {
    return request<PageResult<UserMessageDTO>>(`/user/messages?${buildSearch(query)}`, options);
}

export function markMessageReadApi(id: number, payload: Record<string, PayloadValue>) {
    return put<boolean>(`/user/messages/${id}/read`, payload);
}

export function markAllMessagesReadApi(payload: Record<string, PayloadValue>) {
    return put<boolean>('/user/messages/read-all', payload);
}
