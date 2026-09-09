import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';

const files = {
    list: await readFile(new URL('../role-workbench-h5/src/pages/orders/index.vue', import.meta.url), 'utf8'),
    detail: await readFile(new URL('../role-workbench-h5/src/pages/orders/detail.vue', import.meta.url), 'utf8'),
    preview: await readFile(new URL('../role-workbench-h5/src/pages/store/notify-preview.vue', import.meta.url), 'utf8')
};

test('订单到货通知入口只展示预览并导航到预览页', () => {
    for (const [name, source] of Object.entries(files).slice(0, 2)) {
        assert.doesNotMatch(source, /发送到货通知/, `${name} 仍暴露发送入口文案`);
        assert.match(source, /到货通知预览/, `${name} 缺少预览入口文案`);
        assert.match(source, /goPage\(`\/pages\/store\/notify-preview/, `${name} 未导航到预览页`);
    }
});

test('到货通知预览页明确一期只预览且不产生通知记录', () => {
    assert.match(files.preview, /一期仅展示预览信息，不产生通知记录/);
    assert.doesNotMatch(files.preview, /暂不能发送|计划通知|计划发送|真实发送|发送命令|不会实际发送|可通知/);
});

test('到货通知冻结期间不得新增发送 API 或调用', () => {
    assert.doesNotMatch(Object.values(files).join('\n'), /sendArrival|sendNotice|arrival-notice|发送接口|发送通知\s*\(/i);
});
