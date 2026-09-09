interface InventoryPaymentOrder {
    tradeStatus?: number | null;
    inventoryLockStatus?: number | null;
}

export interface InventoryPaymentGate {
    state: 'confirming' | 'ready' | 'failed' | 'closed';
    canPay: boolean;
    actionText: string;
    message: string;
}

const WAIT_PAYMENT = 10;
const INVENTORY_LOCKED = 20;
const INVENTORY_LOCK_FAILED = 80;

export function inventoryPaymentGate(order?: InventoryPaymentOrder): InventoryPaymentGate {
    if (Number(order?.inventoryLockStatus) === INVENTORY_LOCK_FAILED) {
        return {
            state: 'failed',
            canPay: false,
            actionText: '库存不足',
            message: '库存不足，订单已关闭，请重新选购。'
        };
    }
    if (Number(order?.tradeStatus) !== WAIT_PAYMENT) {
        return {
            state: 'closed',
            canPay: false,
            actionText: '不可支付',
            message: '订单当前状态不可支付，请返回订单列表查看。'
        };
    }
    if (Number(order?.inventoryLockStatus) === INVENTORY_LOCKED) {
        return {
            state: 'ready',
            canPay: true,
            actionText: '继续支付',
            message: ''
        };
    }
    return {
        state: 'confirming',
        canPay: false,
        actionText: '库存确认中',
        message: '正在确认库存，确认成功后即可支付。'
    };
}

export function shouldRefreshInventoryPayment(order?: InventoryPaymentOrder): boolean {
    return inventoryPaymentGate(order).state === 'confirming';
}
