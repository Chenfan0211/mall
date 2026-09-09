import assert from 'node:assert/strict';
import test from 'node:test';
import fs from 'node:fs';

import contractHelpers from './core-loop-contract.cjs';

const {
    assertResponseMatchesContractPath,
    expectedSteps,
    hasServerSandboxAudit,
    requestOptionsForContractStep,
    statusCode,
    validateContractPath,
    validateRefundCorrelation
} = contractHelpers;

test('核心链路状态必须来自共享状态契约', () => {
    assert.equal(statusCode('ORDER_TRADE', 'PAID'), 20);
    assert.equal(statusCode('ORDER_TRADE', 'COMPLETED'), 50);
    assert.equal(statusCode('ORDER_FULFILLMENT', 'PICKED'), 70);
    assert.equal(statusCode('PAYMENT_TRADE', 'SUCCESS'), 30);
    assert.throws(() => statusCode('ORDER_TRADE', 'UNKNOWN'), /status/i);
});

test('退款查询必须同时绑定本次售后、订单和退款单号', () => {
    assert.deepEqual(validateRefundCorrelation({
        afterSaleId: 9001,
        orderId: 8001,
        refundNo: 'RF-SBX-1001'
    }), { afterSaleId: 9001, orderId: 8001, refundNo: 'RF-SBX-1001' });
    assert.throws(() => validateRefundCorrelation({ afterSaleId: 9001, orderId: 8001 }), /refundNo/);
    assert.throws(() => validateRefundCorrelation({ afterSaleId: 9001, refundNo: 'RF-SBX-1001' }), /orderId/);
});

test('Sandbox 审计仅接受服务端 Result.data 的 SANDBOX 标识', () => {
    assert.equal(hasServerSandboxAudit({
        code: '0',
        data: { environmentMode: 'SANDBOX' }
    }), true);

    assert.equal(hasServerSandboxAudit({
        code: '0',
        data: {
            total: 1,
            list: [{ environmentMode: 'SANDBOX', refundStatus: 30 }]
        }
    }), true);

    for (const untrustedValue of [
        { code: '0', environmentMode: 'SANDBOX' },
        { code: '0', data: { environmentMode: 'PROD' } },
        { code: '0', data: { environmentMode: 'sandbox' } },
        { code: '0', data: { total: 0, list: [] } },
        {
            code: '0',
            data: {
                total: 2,
                list: [{ environmentMode: 'SANDBOX' }, { environmentMode: 'PROD' }]
            }
        },
        { code: '0', data: 'https://sandbox.example/audit' },
        'https://sandbox.example/audit'
    ]) {
        assert.equal(hasServerSandboxAudit(untrustedValue), false);
    }
});

test('API 请求方法必须由已验证的流程契约步骤派发', () => {
    assert.deepEqual(requestOptionsForContractStep({
        method: 'POST',
        data: { quantity: 2 },
        params: { orderId: 1001 }
    }), {
        method: 'POST',
        data: { quantity: 2 },
        params: { orderId: 1001 }
    });
});

test('履约对象必须由本次订单响应逐级发现，禁止从 fixture 注入', () => {
    const contract = JSON.parse(fs.readFileSync(
        new URL('../../../deploy/e2e-sandbox-flow.example.json', import.meta.url), 'utf8'));
    assert.equal(Object.hasOwn(contract.fixture, 'outboundId'), false);
    assert.equal(Object.hasOwn(contract.fixture, 'deliveryStationId'), false);
    const names = expectedSteps.map((step) => step.name);
    for (const required of [
        'query-payment',
        'discover-delivery-station', 'discover-delivery', 'discover-loading', 'list-picks',
        'complete-pick', 'list-rechecks', 'complete-recheck', 'complete-loading',
        'confirm-outbound', 'start-delivery', 'arrive-station'
    ]) {
        assert.ok(names.includes(required), `missing ${required}`);
    }
});

test('特权步骤使用独立主体且不包含测试退款或全局分账恢复后门', () => {
    const actors = Object.fromEntries(expectedSteps.map((step) => [step.name, step.actor]));
    assert.equal(actors['sandbox-confirm-payment'], 'buyer');
    assert.equal(actors['complete-pick'], 'picker');
    assert.equal(actors['complete-recheck'], 'loader');
    assert.equal(actors['confirm-outbound'], 'loader');
    assert.equal(actors['arrive-station'], 'driver');
    assert.equal(actors['pickup-partial'], 'station');
    assert.equal(actors['query-order-split'], 'finance');
    assert.equal(actors['approve-aftersale'], 'aftersale');
    assert.equal(actors['request-refund'], 'aftersale');
    assert.equal(actors['query-refund'], 'aftersale');
    assert.ok(expectedSteps.every((step) => !step.path.source.includes('execute')));
    assert.ok(expectedSteps.every((step) => !step.path.source.includes('internal\\/recover')));
});

test('WMS 公开命令不接受客户端操作账号', () => {
    const contract = JSON.parse(fs.readFileSync(
        new URL('../../../deploy/e2e-sandbox-flow.example.json', import.meta.url), 'utf8'));
    for (const name of [
        'complete-pick', 'complete-recheck', 'complete-loading', 'confirm-outbound',
        'start-delivery', 'arrive-station'
    ]) {
        const current = contract.steps.find((step) => step.name === name);
        assert.ok(current, `missing ${name}`);
        assert.equal(Object.hasOwn(current.data ?? {}, 'accountId'), false,
            `${name} must derive operator from authenticated context`);
    }
});

const unsafePaths = [
    ['confirm-outbound', '/api/wms/outbound/orders/../confirm', 'dot-dot segment'],
    ['confirm-outbound', '/api/wms/outbound/orders/./confirm', 'dot segment'],
    ['confirm-outbound', '/api/wms/outbound/orders/%2e%2e/confirm', 'encoded dot-dot segment'],
    ['browse-product', '/api/user/products/not-a-number', 'non-numeric ID'],
    ['browse-product', '/api/user/products/1?shadow=true', 'query string'],
    ['browse-product', '/api/user/products/1#shadow', 'fragment'],
    ['confirm-outbound', '/api/wms/outbound/orders/%2E/confirm', 'encoded canonical-path variant']
];

for (const [stepName, path, description] of unsafePaths) {
    test(`拒绝 ${description}：${path}`, () => {
        assert.throws(() => validateContractPath(stepName, path), /not an allowed|unsafe|canonical/i);
    });
}

test('保留受控数字 ID 的 canonical 路径', () => {
    assert.equal(validateContractPath('confirm-outbound', '/api/wms/outbound/orders/1001/confirm'),
        '/api/wms/outbound/orders/1001/confirm');
});

test('响应 URL 必须与已验证的 canonical contract path 完全一致', () => {
    const contractPath = '/api/wms/outbound/orders/1001/confirm';
    assert.equal(assertResponseMatchesContractPath(
        `https://sandbox.example${contractPath}`, contractPath, 'https://sandbox.example', 'POST', 'POST'
    ), contractPath);
    assert.throws(
        () => assertResponseMatchesContractPath(
            'https://sandbox.example/api/wms/outbound/orders/../confirm', contractPath, 'https://sandbox.example', 'POST', 'POST'
        ),
        /response path mismatch/
    );
});

const e2eBaseUrl = 'https://sandbox.example';
const responseContractPath = '/api/wms/outbound/orders/1001/confirm';

for (const responseUrl of [
    `http://sandbox.example${responseContractPath}`,
    `https://production.example${responseContractPath}`,
    `https://sandbox.example:8443${responseContractPath}`
]) {
    test(`拒绝 origin 不一致的同路径响应：${responseUrl}`, () => {
        assert.throws(
            () => assertResponseMatchesContractPath(responseUrl, responseContractPath, e2eBaseUrl, 'POST', 'POST'),
            /origin mismatch/
        );
    });
}

test('拒绝重定向后的最终 URL 不在受控 origin', () => {
    assert.throws(
        () => assertResponseMatchesContractPath(
            `https://production.example${responseContractPath}`, responseContractPath, e2eBaseUrl, 'POST', 'POST'
        ),
        /origin mismatch/
    );
});

test('拒绝响应 method 与 contract method 不一致', () => {
    assert.throws(
        () => assertResponseMatchesContractPath(
            `https://sandbox.example${responseContractPath}`, responseContractPath, e2eBaseUrl, 'POST', 'GET'
        ),
        /method mismatch/
    );
});

for (const invalidBaseUrl of [
    undefined,
    'ftp://sandbox.example',
    'https://sandbox.example/prefix',
    'https://sandbox.example/?shadow=true',
    'https://sandbox.example/#fragment'
]) {
    test(`拒绝非受控 E2E_BASE_URL：${String(invalidBaseUrl)}`, () => {
        assert.throws(
            () => assertResponseMatchesContractPath(
                `https://sandbox.example${responseContractPath}`, responseContractPath, invalidBaseUrl, 'POST', 'POST'
            ),
            /E2E_BASE_URL/
        );
    });
}
