import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';

const files = {
    api: await readFile(new URL('../role-workbench-h5/src/api/station.ts', import.meta.url), 'utf8'),
    orderDetail: await readFile(new URL('../role-workbench-h5/src/pages/orders/detail.vue', import.meta.url), 'utf8'),
    productSummary: await readFile(new URL('../role-workbench-h5/src/pages/orders/product-summary.vue', import.meta.url), 'utf8'),
    functionalList: await readFile(new URL('../../docs/功能清单-角色工作台.md', import.meta.url), 'utf8')
};

test('角色工作台冻结提货核销写入口，仅保留订单只读展示', () => {
    assert.doesNotMatch(files.api, /export function verifyPickup\s*\(/);
    assert.doesNotMatch(`${files.orderDetail}\n${files.productSummary}`, /verifyPickup\s*\(/);
    assert.match(files.functionalList, /提货核销（后端写入口；角色工作台当前只读，不展示可提交入口）/);
});
