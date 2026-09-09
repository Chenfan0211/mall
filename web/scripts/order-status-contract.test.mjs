import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';

const orderList = await readFile(new URL('../user-h5/src/pages/order/index.vue', import.meta.url), 'utf8');
const orderDetail = await readFile(new URL('../user-h5/src/pages/order/detail.vue', import.meta.url), 'utf8');

test('fulfillStatus 40 remains picking and never acts as after-sale status', () => {
    assert.doesNotMatch(orderList, /tradeStatus\s*===\s*40\s*\|\|\s*item\.fulfillStatus\s*===\s*40/);
    assert.doesNotMatch(orderList, /item\.fulfillStatus\s*===\s*40\)\s*\{\s*return\s*['\"]售后中/);
    assert.doesNotMatch(orderDetail, /tradeStatus\s*===\s*40\s*\|\|\s*order\.value\.fulfillStatus\s*===\s*40/);
    assert.match(orderList, /afterSaleStatus/);
    assert.match(orderDetail, /afterSaleStatus/);
});
