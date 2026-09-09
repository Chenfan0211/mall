import assert from 'node:assert/strict';
import { readFile, readdir } from 'node:fs/promises';
import path from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';
import {
    buildAuthRequestUrl,
    buildRequestUrlWithBase,
    normalizeApiBaseUrl
} from '../user-h5/src/utils/api-url.mjs';

const webRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const repoRoot = path.resolve(webRoot, '..');

async function read(relativePath) {
    return readFile(path.join(repoRoot, relativePath), 'utf8');
}

async function vueFiles(relativeDirectory) {
    const directory = path.join(repoRoot, relativeDirectory);
    const entries = await readdir(directory, { withFileTypes: true });
    const nested = await Promise.all(entries.map(async (entry) => {
        const relativePath = path.join(relativeDirectory, entry.name);
        if (entry.isDirectory()) return vueFiles(relativePath);
        return entry.isFile() && entry.name.endsWith('.vue') ? [relativePath] : [];
    }));
    return nested.flat();
}

function escapeRegex(value) {
    return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function menuPermissionMap(source) {
    return new Map([...source.matchAll(/path:\s*'([^']+)'[\s\S]*?permission:\s*'([^']+)'/g)]
        .map(([, pathValue, permission]) => [pathValue, permission]));
}

function routePermissionMap(source) {
    return new Map([...source.matchAll(/\{\s*path:\s*'([^']+)'[^{}]*?meta:\s*\{([^}]*)\}/g)]
        .map(([, pathValue, meta]) => [pathValue, meta.match(/permission:\s*'([^']+)'/)?.[1]])
        .filter(([, permission]) => permission)
        .map(([pathValue, permission]) => [`/${pathValue.replace(/^\//, '')}`, permission]));
}

function exportedFunction(source, name) {
    const start = source.indexOf(`export function ${name}`);
    assert.notEqual(start, -1, `missing exported function ${name}`);
    const end = source.indexOf('\nexport function ', start + 1);
    return source.slice(start, end === -1 ? source.length : end);
}

function namedFunction(source, name) {
    const start = source.indexOf(`async function ${name}`);
    assert.notEqual(start, -1, `missing handler ${name}`);
    const tail = source.slice(start + 1);
    const next = tail.search(/\n(?:async )?function \w+\(/);
    return source.slice(start, next === -1 ? source.length : start + 1 + next);
}

const staticDisabledWriteButton = /<(?:el-)?button\b[^>]*(?<!:)disabled[^>]*>(?:(?!<\/(?:el-)?button>)[\s\S])*(新增|添加|编辑|导出|发送|发布|停用|手动触发|状态调整|风险标记|转异常|审核|打款|重试)(?:(?!<\/(?:el-)?button>)[\s\S])*<\/(?:el-)?button>/;

const writeContracts = [
    {
        clientFunction: 'approveAfterSale',
        client: 'web/admin/src/api/dashboard.ts',
        view: 'web/admin/src/views/fulfillment/AfterSaleView.vue',
        controller: 'mall-aftersale/src/main/java/com/mall/aftersale/controller/AfterSaleController.java',
        method: 'POST',
        url: '/api/aftersale/after-sales/{id}/audit',
        permission: 'aftersale:audit:approve',
        handler: 'approve',
        handlerCall: 'approve(row)',
        handlerApi: 'approveAfterSale',
        handlerRequest: 'await approveAfterSale(row.id)',
        sql: ['aftersale:audit', 'approve']
    },
    {
        clientFunction: 'rejectAfterSale',
        client: 'web/admin/src/api/dashboard.ts',
        view: 'web/admin/src/views/fulfillment/AfterSaleView.vue',
        controller: 'mall-aftersale/src/main/java/com/mall/aftersale/controller/AfterSaleController.java',
        method: 'PATCH',
        url: '/api/aftersale/after-sales/{id}/audit',
        permission: 'aftersale:audit:reject',
        handler: 'reject',
        handlerCall: 'reject(row)',
        handlerApi: 'rejectAfterSale',
        handlerRequest: 'await rejectAfterSale(row.id)',
        sql: ['aftersale:audit', 'reject']
    },
    {
        clientFunction: 'auditWithdraw',
        client: 'web/admin/src/api/dashboard.ts',
        view: 'web/admin/src/views/finance/WithdrawAuditView.vue',
        controller: 'mall-finance/src/main/java/com/mall/finance/controller/WithdrawController.java',
        method: 'POST',
        url: '/api/finance/withdraws/{id}/audit',
        permission: 'finance:withdraw:approve',
        handler: 'audit',
        handlerCall: "audit(row, '通过')",
        handlerApi: 'auditWithdraw',
        handlerRequest: 'await auditWithdraw(row.id',
        sql: ['finance:withdraw', 'approve']
    },
    {
        clientFunction: 'executeWithdraw',
        client: 'web/admin/src/api/dashboard.ts',
        view: 'web/admin/src/views/finance/WithdrawAuditView.vue',
        controller: 'mall-finance/src/main/java/com/mall/finance/controller/WithdrawController.java',
        method: 'POST',
        url: '/api/finance/withdraws/{id}/pay',
        permission: 'finance:withdraw:pay',
        handler: 'pay',
        handlerCall: 'pay(row)',
        handlerApi: 'executeWithdraw',
        handlerRequest: 'await executeWithdraw(row.id',
        sql: ['finance:withdraw', 'pay']
    }
];

test('admin menu and routes map every path to the same exact permission', async () => {
    const [menu, router] = await Promise.all([
        read('web/admin/src/layouts/menu.ts'),
        read('web/admin/src/router/index.ts')
    ]);
    const menuMap = menuPermissionMap(menu);
    const routeMap = routePermissionMap(router);

    assert.ok(menuMap.size > 0, 'admin menu must declare permissions');
    assert.deepEqual(Object.fromEntries(routeMap), Object.fromEntries(menuMap));
    for (const permission of menuMap.values()) {
        assert.equal(permission.split(':').length, 3, `${permission} must be module:resource:action`);
    }
});

test('admin session only grants exact permissions or the explicit wildcard', async () => {
    const session = await read('web/admin/src/store/session.ts');
    assert.match(session, /return this\.permissions\.includes\(code\);/);
    assert.doesNotMatch(session, /startsWith\(code \+ ':'\)/);
});

test('each retained admin write entry has a method, URL, authority, seed, and success refresh contract', async () => {
    const sql = await read('Sql/mall.sql');
    for (const contract of writeContracts) {
        const [client, view, controller] = await Promise.all([
            read(contract.client), read(contract.view), read(contract.controller)
        ]);
        const clientSource = exportedFunction(client, contract.clientFunction);
        const handlerSource = namedFunction(view, contract.handler);
        const template = view.split('<script')[0];
        const clientUrl = contract.url.replace('{id}', '${id}').replace('/api', '');
        const controllerPath = contract.url.split('/').slice(4).join('/');
        const annotation = `@${contract.method === 'PATCH' ? 'Patch' : 'Post'}Mapping(\"/${controllerPath}\")`;

        assert.match(clientSource, new RegExp(escapeRegex(clientUrl)));
        assert.match(clientSource, new RegExp(`method:\\s*'${contract.method}'`));
        assert.match(template, new RegExp(`v-perm="'${escapeRegex(contract.permission)}'"[^>]*@click="${escapeRegex(contract.handlerCall)}"`));
        assert.match(handlerSource, new RegExp(escapeRegex(contract.handlerApi)));
        assert.match(handlerSource, new RegExp(escapeRegex(contract.handlerRequest)));
        assert.match(handlerSource, /await load\(\);/);
        assert.match(controller, new RegExp(`${escapeRegex(annotation)}[\\s\\S]*?hasAuthority\\('${escapeRegex(contract.permission)}'\\)`));
        assert.match(sql, new RegExp(`'${escapeRegex(contract.sql[0])}', '${escapeRegex(contract.sql[1])}'`));
    }
});

test('admin exposes no confirmation-only or handlerless write action', async () => {
    const [shortage, dashboard] = await Promise.all([
        read('web/admin/src/views/fulfillment/ShortageView.vue'),
        read('web/admin/src/views/dashboard/DashboardView.vue')
    ]);
    assert.doesNotMatch(shortage, /转异常|ElMessageBox|useRouter|router\.push/);
    assert.doesNotMatch(dashboard, /<BIcon name="Download"[^>]*\/>\s*导出/);
});

test('all portal views omit unavailable write controls', async () => {
    const portals = [
        'web/admin/src/views',
        'web/wms-admin/src/views',
        'web/user-h5/src/pages',
        'web/warehouse-h5/src/pages',
        'web/role-workbench-h5/src/pages'
    ];
    const files = (await Promise.all(portals.map(vueFiles))).flat();
    const contents = await Promise.all(files.map(async (file) => [file, await read(file)]));
    const violation = contents.find(([, source]) => staticDisabledWriteButton.test(source));
    assert.equal(violation, undefined, `static disabled write action remains in ${violation?.[0]}`);
});

test('unavailable write scan catches multiline disabled buttons', () => {
    assert.match(`<button
        class="action"
        disabled
    >
        提交审核
    </button>`, staticDisabledWriteButton);
});

test('user H5 URL builder preserves API roots, deduplicates user paths, and stays wired into production request paths', async () => {
    const cases = [
        ['/api', '/user/home/summary', '/api/user/home/summary'],
        ['/api/', '/user/home/summary', '/api/user/home/summary'],
        ['/api/user', '/user/home/summary', '/api/user/home/summary'],
        ['https://host/api', '/user/home/summary', 'https://host/api/user/home/summary'],
        ['https://host/api/user/', '/user/home/summary', 'https://host/api/user/home/summary'],
        ['/api/user', '/user/files/images/presign', '/api/user/files/images/presign']
    ];
    for (const [baseUrl, requestPath, expected] of cases) {
        assert.equal(buildRequestUrlWithBase(normalizeApiBaseUrl(baseUrl), requestPath), expected);
    }
    assert.equal(buildAuthRequestUrl('/api/user', '/auth/password-login'), '/api/auth/password-login');
    assert.equal(buildAuthRequestUrl('https://host/api/user/', '/auth/refresh'), 'https://host/api/auth/refresh');
    const [request, userApi] = await Promise.all([
        read('web/user-h5/src/utils/request.ts'),
        read('web/user-h5/src/api/user.ts')
    ]);
    assert.match(request, /from '\.\/api-url\.mjs';/);
    assert.match(request, /buildRequestCandidates\(API_BASE_URL, RAW_API_BASE_URL, url\)/);
    assert.match(request, /buildAuthRequestUrl\(RAW_API_BASE_URL, '\/auth\/refresh'\)/);
    assert.match(userApi, /post<UserFileUploadTicketDTO>\('\/user\/files\/images\/presign'/);
    assert.match(userApi, /url: ticket\.uploadUrl/);
    assert.match(userApi, /post<UserFileAssetDTO>\(`\/user\/files\/\$\{ticket\.fileNo\}\/complete`/);
    assert.doesNotMatch(userApi, /post<UserFileAssetDTO>\('\/user\/files\/images'/);
});

test('mobile portals ship no seeded credentials or unavailable password recovery flow', async () => {
    const [login, roleStore, authApi, pagesSource, warehouseLogin] = await Promise.all([
        read('web/role-workbench-h5/src/pages/login/index.vue'),
        read('web/role-workbench-h5/src/stores/role.ts'),
        read('web/role-workbench-h5/src/api/auth.ts'),
        read('web/role-workbench-h5/src/pages.json'),
        read('web/warehouse-h5/src/pages/login/index.vue')
    ]);
    const productionAuthSource = [login, roleStore, authApi].join('\n');
    const pagePaths = JSON.parse(pagesSource).pages.map((page) => page.path);

    assert.doesNotMatch(productionAuthSource, /Test@123456|test_station|test_supplier_h5|1380000001[24]/);
    assert.doesNotMatch(login, /defaultCredentials|applyDefaultCredential|忘记密码/);
    assert.doesNotMatch(authApi, /resetPassword|\/auth\/reset-password/);
    assert.equal(pagePaths.includes('pages/login/forgot'), false);
    assert.doesNotMatch(warehouseLogin, /forgotPassword|忘记密码|请联系仓库主管重置密码/);
});
