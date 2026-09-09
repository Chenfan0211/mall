import assert from 'node:assert/strict';
import { mkdtemp, readFile, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { spawnSync } from 'node:child_process';
import test from 'node:test';

const repoRoot = dirname(dirname(dirname(fileURLToPath(import.meta.url))));
const generator = join(repoRoot, 'tools', 'status-contract', 'generate-status-contracts.mjs');
const frontends = ['admin', 'wms-admin', 'user-h5', 'role-workbench-h5', 'warehouse-h5'];

const expectedLabels = {
    ORDER_TRADE: { 10: '待支付', 20: '已支付', 30: '已关闭', 40: '已取消', 50: '已完成' },
    PURCHASE_ORDER: { 10: '待确认', 20: '已确认', 30: '待送货', 40: '送货中', 50: '已收货' },
    SUPPLIER_DELIVERY_ORDER: { 10: '待送货', 20: '送货中', 30: '已到仓', 40: '已收货', 50: '已关闭' },
    WMS_INBOUND_ORDER: { 10: '待到仓', 20: '待收货', 30: '收货中', 40: '已收货待上架', 50: '上架中', 60: '已上架可售' }
};

function runGenerator(...args) {
    return spawnSync(process.execPath, [generator, ...args], {
        cwd: repoRoot,
        encoding: 'utf8'
    });
}

test('generator produces loadable synchronized status contracts for all frontends', async () => {
    const outputRoot = await mkdtemp(join(tmpdir(), 'mall-status-contract-'));
    try {
        const generated = runGenerator('--output-root', outputRoot);
        assert.equal(generated.status, 0, generated.stderr || generated.stdout || '状态契约生成失败');

        const modules = [];
        for (const frontend of frontends) {
            const modulePath = join(outputRoot, 'web', frontend, 'src', 'generated', 'status-contracts.ts');
            modules.push(await import(`${pathToFileURL(modulePath).href}?frontend=${frontend}`));
        }

        for (const [contractName, labels] of Object.entries(expectedLabels)) {
            assert.deepEqual(modules[0].STATUS_LABELS[contractName], labels);
        }
        for (const generatedModule of modules.slice(1)) {
            assert.deepEqual(generatedModule.STATUS_CODES, modules[0].STATUS_CODES);
            assert.deepEqual(generatedModule.STATUS_LABELS, modules[0].STATUS_LABELS);
        }
    } finally {
        await rm(outputRoot, { recursive: true, force: true });
    }
});

test('committed Java and TypeScript generated artifacts are synchronized', () => {
    const checked = runGenerator('--check');
    assert.equal(checked.status, 0, checked.stderr || checked.stdout || '状态契约产物未同步');
});

test('warehouse app maps core WMS states through the generated contract', async () => {
    const source = await readFile(join(repoRoot, 'web', 'warehouse-h5', 'src', 'stores', 'warehouse.ts'), 'utf8');
    for (const reference of [
        'STATUS_CODES.WMS_INBOUND_ORDER.RECEIVING',
        'STATUS_CODES.WMS_PICK_TASK.PICKED',
        'STATUS_CODES.WMS_DELIVERY_ORDER.COMPLETED',
        'STATUS_CODES.WMS_DELIVERY_ORDER.EXCEPTION',
        'STATUS_CODES.WMS_DELIVERY_STATION.ARRIVED'
    ]) {
        assert.match(source, new RegExp(reference.replaceAll('.', '\\.')), `仓库端缺少共享状态引用 ${reference}`);
    }
});
