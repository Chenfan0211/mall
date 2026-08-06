// 团期假数据（列表 + 详情：基础信息/商品池/城市价格 + 发布前校验）

export interface PeriodProduct {
    productName: string;
    supplier: string;
    stock: number;
    limitQty: number;
}
export interface CityPrice {
    city: string;
    price: string;
    freight: string;
    enabled: boolean;
}
export interface PeriodCheck {
    label: string;
    pass: boolean;
    detail: string;
}
export interface PeriodRow {
    periodNo: string;
    periodName: string;
    city: string;
    warehouse: string;
    saleStart: string;
    saleEnd: string;
    deliveryDate: string;
    status: 'draft' | 'published' | 'selling' | 'closed';
    productCount: number;
    products: PeriodProduct[];
    cityPrices: CityPrice[];
    checks: PeriodCheck[];
}

type TagType = 'pri' | 'ok' | 'warn' | 'danger';

export const statusMap: Record<string, { text: string; type: TagType }> = {
    draft: { text: '草稿', type: 'pri' },
    published: { text: '已发布', type: 'ok' },
    selling: { text: '售卖中', type: 'ok' },
    closed: { text: '已结束', type: 'danger' }
};

export const periods: PeriodRow[] = [
    {
        periodNo: 'GP20260709001', periodName: '7月9日 杭州晚市团', city: '杭州', warehouse: '杭州城西仓',
        saleStart: '07-08 20:00', saleEnd: '07-09 10:00', deliveryDate: '07-09', status: 'selling', productCount: 24,
        products: [
            { productName: '散养土鸡蛋', supplier: '农家优选', stock: 560, limitQty: 5 },
            { productName: '有机上海青', supplier: '绿源果蔬', stock: 2000, limitQty: 10 },
            { productName: '冷鲜猪后腿肉', supplier: '双汇冷鲜', stock: 90, limitQty: 3 }
        ],
        cityPrices: [
            { city: '杭州', price: '18.80', freight: '0.00', enabled: true }
        ],
        checks: [
            { label: '团期时间有效', pass: true, detail: '售卖时段与配送日期合规' },
            { label: '商品池非空', pass: true, detail: '共 24 个可售商品' },
            { label: '城市价格已配置', pass: true, detail: '杭州已配置' },
            { label: '库存充足', pass: true, detail: '无零库存商品' }
        ]
    },
    {
        periodNo: 'GP20260710002', periodName: '7月10日 宁波日市团', city: '宁波', warehouse: '宁波北仑仓',
        saleStart: '07-09 20:00', saleEnd: '07-10 09:00', deliveryDate: '07-10', status: 'published', productCount: 18,
        products: [
            { productName: '冷鲜猪后腿肉', supplier: '双汇冷鲜', stock: 90, limitQty: 3 }
        ],
        cityPrices: [
            { city: '宁波', price: '25.60', freight: '2.00', enabled: true }
        ],
        checks: [
            { label: '团期时间有效', pass: true, detail: '售卖时段与配送日期合规' },
            { label: '商品池非空', pass: true, detail: '共 18 个可售商品' },
            { label: '城市价格已配置', pass: true, detail: '宁波已配置' },
            { label: '库存充足', pass: true, detail: '无零库存商品' }
        ]
    },
    {
        periodNo: 'GP20260711003', periodName: '7月11日 苏州晚市团', city: '苏州', warehouse: '苏州工业园仓',
        saleStart: '07-10 20:00', saleEnd: '07-11 10:00', deliveryDate: '07-11', status: 'draft', productCount: 6,
        products: [
            { productName: '烟台红富士苹果', supplier: '鲜果直供', stock: 0, limitQty: 8 }
        ],
        cityPrices: [
            { city: '苏州', price: '', freight: '', enabled: false }
        ],
        checks: [
            { label: '团期时间有效', pass: true, detail: '售卖时段与配送日期合规' },
            { label: '商品池非空', pass: true, detail: '共 6 个商品' },
            { label: '城市价格已配置', pass: false, detail: '苏州未配置售价，不可发布' },
            { label: '库存充足', pass: false, detail: '「烟台红富士苹果」库存为 0' }
        ]
    }
];
