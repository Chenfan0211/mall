import assert from 'node:assert/strict';
import test from 'node:test';

import {
    inventoryPaymentGate,
    shouldRefreshInventoryPayment
} from '../user-h5/src/utils/inventory-payment-gate.ts';

test('库存锁定中时禁止发起支付并提示库存确认中', () => {
    assert.deepEqual(inventoryPaymentGate({ tradeStatus: 10, inventoryLockStatus: 10 }), {
        state: 'confirming',
        canPay: false,
        actionText: '库存确认中',
        message: '正在确认库存，确认成功后即可支付。'
    });
});

test('只有待付款且库存已锁定的订单允许支付', () => {
    assert.deepEqual(inventoryPaymentGate({ tradeStatus: 10, inventoryLockStatus: 20 }), {
        state: 'ready',
        canPay: true,
        actionText: '继续支付',
        message: ''
    });
    assert.equal(inventoryPaymentGate({ tradeStatus: 20, inventoryLockStatus: 20 }).canPay, false);
});

test('库存锁定失败时停止支付并明确提示库存不足', () => {
    assert.deepEqual(inventoryPaymentGate({ tradeStatus: 30, inventoryLockStatus: 80 }), {
        state: 'failed',
        canPay: false,
        actionText: '库存不足',
        message: '库存不足，订单已关闭，请重新选购。'
    });
});

test('库存状态缺失时采用安全默认值并继续等待真实状态', () => {
    assert.equal(inventoryPaymentGate({ tradeStatus: 10 }).state, 'confirming');
    assert.equal(inventoryPaymentGate({ tradeStatus: 10 }).canPay, false);
});

test('仅库存确认中的订单需要自动刷新真实状态', () => {
    assert.equal(shouldRefreshInventoryPayment({ tradeStatus: 10, inventoryLockStatus: 10 }), true);
    assert.equal(shouldRefreshInventoryPayment({ tradeStatus: 10, inventoryLockStatus: 20 }), false);
    assert.equal(shouldRefreshInventoryPayment({ tradeStatus: 30, inventoryLockStatus: 80 }), false);
});
