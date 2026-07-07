import type { UserProductCardDTO } from '@/api/user';

export const shopImageAssets = {
    bannerFruit: '/static/user-home/shop-home.jpg',
    promoGarden: '/static/user-home/shop-seafood.jpg',
    promoNew: '/static/user-home/shop-list.jpg',
    promoBreakfast: '/static/user-home/shop-bakery.jpg',
    productFresh: '/static/user-home/shop-home.jpg',
    home: '/static/user-home/shop-home.jpg',
    list: '/static/user-home/shop-list.jpg',
    category: '/static/user-home/shop-category.jpg',
    cart: '/static/user-home/shop-cart.jpg',
    mine: '/static/user-home/shop-mine.jpg',
    order: '/static/user-home/shop-order.jpg',
    detail: '/static/user-home/shop-detail.jpg',
    detail2: '/static/user-home/shop-detail2.jpg',
    seafood: '/static/user-home/shop-seafood.jpg',
    cooked: '/static/user-home/shop-cooked.jpg',
    meat: '/static/user-home/shop-meat.jpg',
    bakery: '/static/user-home/shop-bakery.jpg',
    grain: '/static/user-home/shop-grain.jpg'
};

export const categoryIconAssets = {
    all: '/static/user-home/shop-category.jpg',
    fruit: '/static/user-home/shop-home.jpg',
    vegetable: '/static/user-home/shop-category.jpg',
    seafood: '/static/user-home/shop-seafood.jpg',
    cooked: '/static/user-home/shop-cooked.jpg',
    meat: '/static/user-home/shop-meat.jpg',
    snack: '/static/user-home/shop-list.jpg',
    breakfast: '/static/user-home/shop-bakery.jpg',
    dairy: '/static/user-home/shop-home.jpg',
    grain: '/static/user-home/shop-grain.jpg'
};

export const fallbackProductImages = [
    shopImageAssets.detail,
    shopImageAssets.list,
    shopImageAssets.category,
    shopImageAssets.bakery,
    shopImageAssets.grain,
    shopImageAssets.mine,
    shopImageAssets.order,
    shopImageAssets.seafood,
    shopImageAssets.meat,
    shopImageAssets.cooked
];

export function normalizeCategoryName(value?: string) {
    const text = String(value || '').trim();
    if (!text) {
        return '全部';
    }
    if (text.length <= 4) {
        return text;
    }
    return text.slice(0, 4);
}

export function withProductImages(rows: UserProductCardDTO[]) {
    return rows.map((item, index) => ({
        ...item,
        mainImageUrl: item.mainImageUrl || fallbackProductImages[index % fallbackProductImages.length]
    }));
}

export function isSoldout(item: UserProductCardDTO) {
    return Number(item.availableQty || 0) <= 0;
}

export function productSpecText(item: UserProductCardDTO) {
    return item.skuName || item.saleSpecText || '默认规格';
}

export function productPickupText(value?: string) {
    if (!value) {
        return '待定';
    }
    const matched = value.match(/(\d{4})-(\d{1,2})-(\d{1,2})/);
    if (matched) {
        return `${matched[2].padStart(2, '0')}-${matched[3].padStart(2, '0')}`;
    }
    const relativeDayMap: Record<string, number> = {
        今日: 0,
        今天: 0,
        明日: 1,
        明天: 1,
        后日: 2,
        后天: 2
    };
    const relativeDay = Object.keys(relativeDayMap).find((key) => value.includes(key));
    if (relativeDay) {
        const date = new Date();
        date.setDate(date.getDate() + relativeDayMap[relativeDay]);
        return `${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
    }
    const shortMatched = value.match(/(\d{1,2})[./-](\d{1,2})/);
    if (shortMatched) {
        return `${shortMatched[1].padStart(2, '0')}-${shortMatched[2].padStart(2, '0')}`;
    }
    return value.replace(/\s.*$/, '').slice(0, 8);
}

export function productOldPrice(item: UserProductCardDTO) {
    // 原价(划线价)取后端市场价，仅在高于售价时展示；不再前端伪造。
    const market = Number(item.marketPrice || 0);
    const sale = Number(item.salePrice || item.minSalePrice || 0);
    if (!Number.isFinite(market) || market <= 0 || market <= sale) {
        return '';
    }
    return market.toFixed(2);
}
