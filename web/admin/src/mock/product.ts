// 商品与团期假数据（商品中心 / 类目 / 榜单标签 / 团期）

export interface SaleSpec {
    specName: string;
    price: string;
    stock: number;
}
export interface StockSpec {
    specName: string;
    unit: string;
    ratio: number;
}
export interface ProductRow {
    productNo: string;
    productName: string;
    supplier: string;
    category: string;
    auditStatus: 'pending' | 'passed' | 'rejected';
    saleStatus: 'on' | 'off';
    city: string;
    price: string;
    stock: number;
    image: string;
    saleSpecs: SaleSpec[];
    stockSpecs: StockSpec[];
}

export const products: ProductRow[] = [
    { productNo: 'PRD20260708045', productName: '本地新鲜番茄', supplier: '绿源果蔬', category: '蔬菜/茄果', auditStatus: 'pending', saleStatus: 'off', city: '杭州', price: '3.90', stock: 1200, image: '🍅', saleSpecs: [{ specName: '500g/份', price: '3.90', stock: 800 }, { specName: '1kg/份', price: '7.40', stock: 400 }], stockSpecs: [{ specName: '整箱', unit: '箱', ratio: 20 }] },
    { productNo: 'PRD20260708032', productName: '散养土鸡蛋', supplier: '农家优选', category: '蛋品', auditStatus: 'passed', saleStatus: 'on', city: '杭州', price: '18.80', stock: 560, image: '🥚', saleSpecs: [{ specName: '10枚/盒', price: '18.80', stock: 560 }], stockSpecs: [{ specName: '整托', unit: '托', ratio: 30 }] },
    { productNo: 'PRD20260708028', productName: '冷鲜猪后腿肉', supplier: '双汇冷鲜', category: '肉禽', auditStatus: 'passed', saleStatus: 'on', city: '宁波', price: '25.60', stock: 90, image: '🥩', saleSpecs: [{ specName: '500g/份', price: '25.60', stock: 90 }], stockSpecs: [{ specName: '整片', unit: 'kg', ratio: 1 }] },
    { productNo: 'PRD20260708015', productName: '烟台红富士苹果', supplier: '鲜果直供', category: '水果/仁果', auditStatus: 'rejected', saleStatus: 'off', city: '苏州', price: '5.50', stock: 0, image: '🍎', saleSpecs: [{ specName: '1kg/份', price: '5.50', stock: 0 }], stockSpecs: [{ specName: '整箱', unit: '箱', ratio: 10 }] },
    { productNo: 'PRD20260708009', productName: '有机上海青', supplier: '绿源果蔬', category: '蔬菜/叶菜', auditStatus: 'passed', saleStatus: 'on', city: '杭州', price: '2.80', stock: 2000, image: '🥬', saleSpecs: [{ specName: '400g/份', price: '2.80', stock: 2000 }], stockSpecs: [{ specName: '整箱', unit: '箱', ratio: 25 }] }
];

type TagType = 'pri' | 'ok' | 'warn' | 'danger';
type StatusMeta = { text: string; type: TagType };

export const auditStatusMap: Record<string, StatusMeta> = { pending: { text: '待审核', type: 'warn' }, passed: { text: '已通过', type: 'ok' }, rejected: { text: '已驳回', type: 'danger' } };
export const saleStatusMap: Record<string, StatusMeta> = { on: { text: '在售', type: 'ok' }, off: { text: '未上架', type: 'pri' } };

// 展示类目（树形两级）
export interface DisplayCategory {
    code: string;
    name: string;
    sort: number;
    status: 'on' | 'off';
    children?: DisplayCategory[];
}
export const displayCategories: DisplayCategory[] = [
    { code: 'C-VEG', name: '蔬菜', sort: 1, status: 'on', children: [
        { code: 'C-VEG-LEAF', name: '叶菜', sort: 1, status: 'on' },
        { code: 'C-VEG-FRUIT', name: '茄果', sort: 2, status: 'on' }
    ] },
    { code: 'C-FRT', name: '水果', sort: 2, status: 'on', children: [
        { code: 'C-FRT-POME', name: '仁果', sort: 1, status: 'on' },
        { code: 'C-FRT-CITRUS', name: '柑橘', sort: 2, status: 'off' }
    ] },
    { code: 'C-MEAT', name: '肉禽蛋', sort: 3, status: 'on', children: [
        { code: 'C-MEAT-PORK', name: '猪肉', sort: 1, status: 'on' },
        { code: 'C-MEAT-EGG', name: '蛋品', sort: 2, status: 'on' }
    ] }
];

// 统计类目（单级）
export interface StatCategory {
    code: string;
    name: string;
    sort: number;
    boundCount: number;
    status: 'on' | 'off';
}
export const statCategories: StatCategory[] = [
    { code: 'S-FRESH', name: '生鲜', sort: 1, boundCount: 128, status: 'on' },
    { code: 'S-GROCERY', name: '粮油副食', sort: 2, boundCount: 64, status: 'on' },
    { code: 'S-DAIRY', name: '乳品烘焙', sort: 3, boundCount: 32, status: 'on' },
    { code: 'S-FROZEN', name: '冷冻速食', sort: 4, boundCount: 18, status: 'off' }
];

// 榜单标签
export interface RankTag {
    tagCode: string;
    tagName: string;
    productName: string;
    rank: number;
    city: string;
    valid: boolean;
    conflict: string;
}
export const rankTags: RankTag[] = [
    { tagCode: 'HOT', tagName: '热销榜', productName: '散养土鸡蛋', rank: 1, city: '杭州', valid: true, conflict: '' },
    { tagCode: 'HOT', tagName: '热销榜', productName: '有机上海青', rank: 2, city: '杭州', valid: true, conflict: '' },
    { tagCode: 'NEW', tagName: '新品榜', productName: '本地新鲜番茄', rank: 1, city: '杭州', valid: false, conflict: '商品未通过审核，不可上榜' },
    { tagCode: 'HOT', tagName: '热销榜', productName: '烟台红富士苹果', rank: 3, city: '苏州', valid: false, conflict: '商品已下架且库存为 0' }
];
