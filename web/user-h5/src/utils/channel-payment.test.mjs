import assert from 'node:assert/strict';
import test from 'node:test';

import {
    getLoginCode,
    resolveChannelMode,
    resolveAuthoritativePaymentStatus,
    runPaymentFlow
} from './channel-payment.mjs';
import { buildSandboxConfirmPayload, buildWechatLoginPayload } from './user-api-payloads.mjs';

test('未知渠道模式安全降级为 prod', () => {
    assert.equal(resolveChannelMode('sandbox'), 'sandbox');
    assert.equal(resolveChannelMode('preview'), 'prod');
    assert.equal(resolveChannelMode(undefined), 'prod');
});

test('Sandbox 登录只返回受控 alias 且不会调用 uni.login', async () => {
    let loginCalls = 0;
    const code = await getLoginCode({
        mode: 'sandbox',
        sandboxAlias: 'buyer-a',
        requestWechatCode: async () => {
            loginCalls += 1;
            return 'real-wechat-code';
        }
    });

    assert.equal(code, 'buyer-a');
    assert.equal(loginCalls, 0);
});

test('prod 登录调用微信 code 提供者', async () => {
    let loginCalls = 0;
    const code = await getLoginCode({
        mode: 'prod',
        sandboxAlias: 'buyer-a',
        requestWechatCode: async () => {
            loginCalls += 1;
            return 'real-wechat-code';
        }
    });

    assert.equal(code, 'real-wechat-code');
    assert.equal(loginCalls, 1);
});

test('Sandbox 支付只提交幂等键，确认后查询支付单和订单才判定成功', async () => {
    const calls = [];
    const result = await runPaymentFlow({
        mode: 'sandbox',
        paymentEnabled: false,
        orderId: 101,
        idempotentKey: 'pay-101',
        createPrepay: async (orderId, idempotentKey) => {
            calls.push(['create', orderId, idempotentKey]);
            return { payNo: 'PAY-101' };
        },
        confirmSandbox: async (orderId, payNo, idempotentKey) => {
            calls.push(['confirm', orderId, payNo, idempotentKey]);
        },
        requestPayment: async () => {
            calls.push(['requestPayment']);
        },
        queryPayment: async (orderId, payNo) => {
            calls.push(['queryPayment', orderId, payNo]);
            return { tradeStatus: 30, environmentMode: 'SANDBOX' };
        },
        queryOrder: async (orderId) => {
            calls.push(['queryOrder', orderId]);
            return { id: orderId, tradeStatus: 20, payStatus: 30 };
        }
    });

    assert.deepEqual(calls, [
        ['create', 101, 'pay-101'],
        ['confirm', 101, 'PAY-101', 'pay-101'],
        ['queryPayment', 101, 'PAY-101'],
        ['queryOrder', 101]
    ]);
    assert.equal(result.status, 'success');
});

test('Sandbox 支付在二次查询未确认时不得显示成功', async () => {
    let queriedOrder = false;
    const result = await runPaymentFlow({
        mode: 'sandbox',
        paymentEnabled: false,
        orderId: 102,
        idempotentKey: 'pay-102',
        createPrepay: async () => ({ payNo: 'PAY-102' }),
        confirmSandbox: async () => {},
        requestPayment: async () => {
            throw new Error('Sandbox 不应调用真实支付');
        },
        queryPayment: async () => ({ tradeStatus: 10, environmentMode: 'SANDBOX' }),
        queryOrder: async () => {
            queriedOrder = true;
            return { id: 102, tradeStatus: 10 };
        }
    });

    assert.equal(queriedOrder, true);
    assert.equal(result.status, 'pending');
});

test('prod 支付未显式启用时不发起支付并说明原因', async () => {
    const result = await runPaymentFlow({
        mode: 'prod',
        paymentEnabled: false,
        orderId: 103,
        idempotentKey: 'pay-103',
        createPrepay: async () => {
            throw new Error('不应创建支付单');
        },
        confirmSandbox: async () => {
            throw new Error('不应确认 Sandbox');
        },
        requestPayment: async () => {
            throw new Error('不应调用真实支付');
        },
        queryPayment: async () => ({ tradeStatus: 10 }),
        queryOrder: async () => ({ id: 103, tradeStatus: 10 })
    });

    assert.deepEqual(result, { status: 'disabled', message: '真实支付渠道未启用' });
});

test('prod 支付启用后调用真实支付分支且不降级为 Sandbox', async () => {
    let realPaymentCalls = 0;
    let sandboxConfirmCalls = 0;
    const result = await runPaymentFlow({
        mode: 'prod',
        paymentEnabled: true,
        orderId: 104,
        idempotentKey: 'pay-104',
        createPrepay: async () => ({ payNo: 'PAY-104', nonceStr: 'nonce' }),
        confirmSandbox: async () => {
            sandboxConfirmCalls += 1;
        },
        requestPayment: async () => {
            realPaymentCalls += 1;
        },
        queryPayment: async () => ({ tradeStatus: 30, environmentMode: 'PROD' }),
        queryOrder: async () => ({ id: 104, tradeStatus: 20, payStatus: 30 })
    });

    assert.equal(realPaymentCalls, 1);
    assert.equal(sandboxConfirmCalls, 0);
    assert.equal(result.status, 'success');
});

test('支付结果只有支付单和订单都由服务端确认已支付才成功', () => {
    assert.equal(
        resolveAuthoritativePaymentStatus('PAY-201', { tradeStatus: 30 }, { tradeStatus: 20, payStatus: 30 }),
        'success'
    );
    assert.equal(
        resolveAuthoritativePaymentStatus('PAY-201', { tradeStatus: 30 }, { tradeStatus: 10, payStatus: 10 }),
        'processing'
    );
    assert.equal(resolveAuthoritativePaymentStatus('', { tradeStatus: 30 }, { tradeStatus: 20, payStatus: 30 }), 'processing');
});

test('用户登录和 Sandbox 确认请求只构造允许字段', () => {
    assert.deepEqual(
        buildWechatLoginPayload('buyer-a', 'wechat-device-1'),
        { code: 'buyer-a', deviceIdempotentKey: 'wechat-device-1' }
    );
    assert.deepEqual(buildSandboxConfirmPayload('confirm-201'), { idempotentKey: 'confirm-201' });
});

test('支付查询环境与静态包渠道不一致时拒绝确认成功', async () => {
    await assert.rejects(() => runPaymentFlow({
        mode: 'sandbox',
        paymentEnabled: false,
        orderId: 105,
        idempotentKey: 'pay-105',
        createPrepay: async () => ({ payNo: 'PAY-105' }),
        confirmSandbox: async () => {},
        requestPayment: async () => {},
        queryPayment: async () => ({ tradeStatus: 30, environmentMode: 'PROD' }),
        queryOrder: async () => ({ id: 105, tradeStatus: 20, payStatus: 30 })
    }), /支付环境不匹配/);
});
