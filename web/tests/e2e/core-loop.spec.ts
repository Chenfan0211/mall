import { expect, test, type APIRequestContext, type APIResponse, type Page, type Response } from '@playwright/test';
import contractHelpers from './core-loop-contract.cjs';

const {
    assertResponseMatchesContractPath,
    expectedSteps,
    hasServerSandboxAudit,
    isResponseForContract,
    parseE2EBaseUrl,
    requestOptionsForContractStep,
    statusCode,
    validateContractPath,
    validateRefundCorrelation
} = contractHelpers;

type ActorName = 'buyer' | 'picker' | 'loader' | 'driver' | 'station' | 'finance' | 'aftersale';
type FlowValue = string | number | boolean | null | FlowValue[] | { [key: string]: FlowValue };
type FlowStep = {
    name: string;
    actor: ActorName;
    method: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
    path: string;
    data?: FlowValue;
    params?: Record<string, FlowValue>;
    requiresSandboxAudit: boolean;
};
type ActorConfig = {
    username: string;
    password: string;
    portalCode: string;
    expectedSubjectType: number;
    expectedSubjectId?: number;
};
type SandboxFlowContract = {
    environmentMode: 'SANDBOX';
    login: { alias: 'buyer-a'; deviceIdempotentKey: string };
    fixture: { productId: number };
    actors: Record<Exclude<ActorName, 'buyer'>, ActorConfig>;
    steps: FlowStep[];
};
type FlowContext = Record<string, string | number>;
type JsonResponse = Pick<APIResponse, 'status' | 'url' | 'json'>;

const sandboxAuditSteps = new Set(['sandbox-confirm-payment', 'query-payment', 'query-refund']);
const sandboxLoginPath = '/api/auth/wechat-mini-program/login';
const passwordLoginPath = '/api/auth/password-login';
const expectedSubjectTypes: Record<Exclude<ActorName, 'buyer'>, number> = {
    picker: 3,
    loader: 3,
    driver: 3,
    station: 4,
    finance: 1,
    aftersale: 1
};
const sampleContext: FlowContext = {
    orderId: 1,
    payNo: 'PAY-SAMPLE',
    orderItemId1: 1,
    orderItemId2: 2,
    orderItemQty1: 1,
    orderItemQty2: 1,
    deliveryId: 1,
    outboundId: 1,
    deliveryStationId: 1,
    loadingId: 1,
    waveId: 1,
    pickId: 1,
    pickRequiredQty: 1,
    recheckId: 1,
    recheckRequiredQty: 1,
    loadingRequiredQty: 1,
    afterSaleId: 1,
    refundNo: 'RF-SAMPLE',
    pickerAccountId: 1,
    loaderAccountId: 2,
    driverAccountId: 3,
    stationAccountId: 4,
    financeAccountId: 5,
    aftersaleAccountId: 6,
    stationId: 1,
    refundAmount: '0.01'
};

function resolveValue(value: FlowValue | undefined, context: FlowContext): any {
    if (typeof value === 'string') {
        const exact = value.match(/^\{\{([A-Za-z][A-Za-z0-9]*)}}$/);
        if (exact) {
            expect(context[exact[1]], `缺少动态业务键 ${exact[1]}`).not.toBeUndefined();
            return context[exact[1]];
        }
        return value.replace(/\{([A-Za-z][A-Za-z0-9]*)}/g, (_match, key: string) => {
            expect(context[key], `缺少动态路径业务键 ${key}`).not.toBeUndefined();
            return String(context[key]);
        });
    }
    if (Array.isArray(value)) return value.map((item) => resolveValue(item, context));
    if (value && typeof value === 'object') {
        return Object.fromEntries(Object.entries(value).map(([key, item]) => [key, resolveValue(item, context)]));
    }
    return value;
}

function sandboxContract(): SandboxFlowContract {
    const raw = process.env.E2E_SANDBOX_FLOW_CONTRACT;
    expect(raw, '缺少 E2E_SANDBOX_FLOW_CONTRACT；没有认证 Sandbox fixture 时不得报告业务闭环').toBeTruthy();
    const contract = JSON.parse(raw!) as SandboxFlowContract;
    expect(contract.environmentMode).toBe('SANDBOX');
    expect(contract.login.alias).toBe('buyer-a');
    expect(contract.fixture.productId).toBeGreaterThan(0);
    expect(contract.steps).toHaveLength(expectedSteps.length);
        contract.steps.forEach((step, index) => {
        const expected = expectedSteps[index];
        expect(step.name).toBe(expected.name);
        expect(step.actor).toBe(expected.actor);
        expect(step.method).toBe(expected.method);
        const samplePath = resolveValue(step.path, sampleContext);
        expect(validateContractPath(step.name, samplePath), `${step.name} 只能调用固定领域接口`).toBe(samplePath);
            expect(step.requiresSandboxAudit).toBe(sandboxAuditSteps.has(step.name));
            if (step.name === 'query-refund') {
                validateRefundCorrelation(resolveValue(step.params, sampleContext));
            }
    });
    for (const [actorName, expectedType] of Object.entries(expectedSubjectTypes)) {
        const actor = contract.actors[actorName as keyof typeof contract.actors];
        expect(actor, `缺少独立 ${actorName} Sandbox 身份`).toBeTruthy();
        expect(actor.expectedSubjectType, `${actorName} 主体类型不匹配`).toBe(expectedType);
        expect(actor.username).toBeTruthy();
        expect(actor.password).toBeTruthy();
        expect(actor.portalCode).toBeTruthy();
    }
    return contract;
}

function resolveStep(step: FlowStep, context: FlowContext) {
    const path = resolveValue(step.path, context) as string;
    validateContractPath(step.name, path);
    return {
        ...step,
        path,
        data: resolveValue(step.data, context),
        params: resolveValue(step.params, context) as Record<string, string | number> | undefined
    };
}

async function responseBody(response: JsonResponse, stepName: string) {
    expect(response.status(), `${stepName} HTTP 状态`).toBe(200);
    const body = await response.json();
    expect(body.code, `${stepName} 统一结果`).toBe('0');
    return body;
}

async function assertSandboxResponse(response: JsonResponse, step: ReturnType<typeof resolveStep>, expectedBaseUrl: URL) {
    const actualUrl = new URL(response.url());
    expect(actualUrl.origin, `${step.name} 响应 origin`).toBe(expectedBaseUrl.origin);
    expect(actualUrl.pathname, `${step.name} pathname`).toBe(step.path);
    const actualParams = [...actualUrl.searchParams.entries()].sort();
    const expectedParams = Object.entries(step.params ?? {}).map(([key, value]) => [key, String(value)]).sort();
    expect(actualParams, `${step.name} query 参数`).toEqual(expectedParams);
    const body = await responseBody(response, step.name);
    if (step.requiresSandboxAudit) {
        expect(hasServerSandboxAudit(body), `${step.name} 必须返回服务端 Sandbox 审计字段`).toBeTruthy();
    }
    return body.data;
}

async function assertSandboxLoginResponse(response: Response, expectedBaseUrl: URL) {
    expect(assertResponseMatchesContractPath(
        response.url(), sandboxLoginPath, expectedBaseUrl, 'POST', response.request().method()
    )).toBe(sandboxLoginPath);
    const body = await responseBody(response, 'sandbox-login');
    expect(body.data?.environmentMode, 'Sandbox 登录必须返回服务端环境标识').toBe('SANDBOX');
    expect(body.data?.accessToken, 'Sandbox 登录必须返回会话令牌').toBeTruthy();
}

async function requestStep(
    request: APIRequestContext,
    step: ReturnType<typeof resolveStep>,
    headers: Record<string, string>
) {
    return request.fetch(step.path, {
        ...requestOptionsForContractStep(step),
        headers
    });
}

function waitForStepResponse(page: Page, stepName: string, expectedBaseUrl: URL) {
    const expected = expectedSteps.find((item) => item.name === stepName)!;
    return page.waitForResponse((response) => {
        const actual = new URL(response.url());
        return actual.origin === expectedBaseUrl.origin
            && response.request().method() === expected.method
            && expected.path.test(actual.pathname);
    });
}

async function loginActors(request: APIRequestContext, contract: SandboxFlowContract, expectedBaseUrl: URL) {
    const tokens = new Map<ActorName, string>();
    const accountIds = new Set<number>();
    const actorAccountIds = new Map<Exclude<ActorName, 'buyer'>, number>();
    for (const [name, config] of Object.entries(contract.actors) as [Exclude<ActorName, 'buyer'>, ActorConfig][]) {
        const response = await request.post(passwordLoginPath, {
            data: { username: config.username, password: config.password, portalCode: config.portalCode }
        });
        expect(new URL(response.url()).origin).toBe(expectedBaseUrl.origin);
        const login = (await responseBody(response, `${name}-login`)).data;
        expect(login.environmentMode).toBe('SANDBOX');
        expect(login.account?.subjectType).toBe(config.expectedSubjectType);
        if (config.expectedSubjectId !== undefined) expect(login.account?.subjectId).toBe(config.expectedSubjectId);
        expect(login.account?.loginPortalCode).toBe(config.portalCode);
        const accountId = Number(login.account?.id);
        expect(accountId).toBeGreaterThan(0);
        expect(accountIds.has(accountId), `${name} 不得复用其他职责账号`).toBe(false);
        accountIds.add(accountId);
        actorAccountIds.set(name, accountId);
        tokens.set(name, login.accessToken);
    }
    return { tokens, actorAccountIds };
}

function pageList(data: any): any[] {
    return Array.isArray(data?.list) ? data.list : [];
}

test.describe('Sandbox 业务闭环 E2E', () => {
    test('使用独立主体和同一订单业务键完成交易、履约、分账及退款', async ({ page, request }) => {
        expect(process.env.E2E_ENVIRONMENT_MODE, 'E2E 只能连接 Sandbox').toBe('SANDBOX');
        const expectedBaseUrl = parseE2EBaseUrl(process.env.E2E_BASE_URL);
        const contract = sandboxContract();
        const context: FlowContext = { ...contract.fixture };
        const step = (name: string) => contract.steps.find((item) => item.name === name)!;
        const privileged = await loginActors(request, contract, expectedBaseUrl);
        for (const [name, accountId] of privileged.actorAccountIds) {
            context[`${name}AccountId`] = accountId;
        }

        await page.goto('/pages/login/index');
        await expect(page.getByText('Sandbox 模拟环境')).toBeVisible();
        await page.getByText('我已阅读并同意《用户协议》和《隐私协议》').click();
        const loginResponse = page.waitForResponse((response) => isResponseForContract(
            response.url(), sandboxLoginPath, expectedBaseUrl, 'POST', response.request().method()
        ));
        await page.getByRole('button', { name: 'Sandbox 模拟登录' }).click();
        await assertSandboxLoginResponse(await loginResponse, expectedBaseUrl);
        await page.waitForURL(/\/pages\/home\/index/);

        const browseStep = resolveStep(step('browse-product'), context);
        const browseResponse = waitForStepResponse(page, browseStep.name, expectedBaseUrl);
        await page.goto(`/pages/product/detail?id=${browseStep.path.split('/').pop()}`);
        await assertSandboxResponse(await browseResponse, browseStep, expectedBaseUrl);

        const addStep = resolveStep(step('add-cart'), context);
        const addCartResponse = waitForStepResponse(page, addStep.name, expectedBaseUrl);
        await page.getByRole('button', { name: '加入购物车' }).click();
        await assertSandboxResponse(await addCartResponse, addStep, expectedBaseUrl);

        await page.goto('/pages/cart/index');
        const submitStep = resolveStep(step('submit-order'), context);
        const submitOrderResponse = waitForStepResponse(page, submitStep.name, expectedBaseUrl);
        await page.getByRole('button', { name: '去结算' }).click();
        await page.getByRole('button', { name: '提交订单' }).click();
        const order = await assertSandboxResponse(await submitOrderResponse, submitStep, expectedBaseUrl);
        context.orderId = Number(order.id);
        context.stationId = Number(order.stationId);
        expect(context.orderId).toBeGreaterThan(0);
        await page.waitForURL(new RegExp(`/pages/payment/index\\?orderId=${context.orderId}`));

        const createPaymentResponse = waitForStepResponse(page, 'create-payment', expectedBaseUrl);
        const confirmPaymentResponse = waitForStepResponse(page, 'sandbox-confirm-payment', expectedBaseUrl);
        const queryPaymentResponse = waitForStepResponse(page, 'query-payment', expectedBaseUrl);
        await page.getByRole('button', { name: '确认模拟支付' }).click();
        await page.getByRole('button', { name: '确认支付' }).click();
        const prepay = await assertSandboxResponse(await createPaymentResponse,
            resolveStep(step('create-payment'), context), expectedBaseUrl);
        context.payNo = String(prepay.payNo);
        const paid = await assertSandboxResponse(await confirmPaymentResponse,
            resolveStep(step('sandbox-confirm-payment'), context), expectedBaseUrl);
        expect(paid.orderId).toBe(context.orderId);
        expect(paid.payNo).toBe(context.payNo);
        expect(paid.tradeStatus).toBe(statusCode('PAYMENT_TRADE', 'SUCCESS'));
        const queriedPayment = await assertSandboxResponse(await queryPaymentResponse,
            resolveStep(step('query-payment'), context), expectedBaseUrl);
        expect(queriedPayment.orderId).toBe(context.orderId);
        expect(queriedPayment.payNo).toBe(context.payNo);
        expect(queriedPayment.tradeStatus).toBe(statusCode('PAYMENT_TRADE', 'SUCCESS'));

        const refreshStep = resolveStep(step('refresh-order-status'), context);
        const refreshResponse = waitForStepResponse(page, refreshStep.name, expectedBaseUrl);
        await page.goto(`/pages/order/detail?id=${context.orderId}`);
        const refreshedOrder = await assertSandboxResponse(await refreshResponse, refreshStep, expectedBaseUrl);
        expect(refreshedOrder.id).toBe(context.orderId);

        const buyerToken = await page.evaluate(() => localStorage.getItem('mall_user_h5_token'));
        expect(buyerToken).toBeTruthy();
        privileged.tokens.set('buyer', buyerToken!);

        const listItemsStep = resolveStep(step('list-order-items'), context);
        let items: any[] = [];
        await expect.poll(async () => {
            const itemsResponse = await requestStep(request, listItemsStep, { Authorization: `Bearer ${buyerToken}` });
            items = pageList(await assertSandboxResponse(itemsResponse, listItemsStep, expectedBaseUrl));
            if (items.length < 2 || items.some((item) => item.orderId !== context.orderId
                || Number(item.deliveryStationId) <= 0)) return 0;
            return new Set(items.map((item) => Number(item.deliveryStationId))).size;
        }, {
            message: '截团事件必须为本次订单的全部商品行绑定同一配送站记录',
            timeout: 120_000,
            intervals: [1_000, 2_000, 5_000]
        }).toBe(1);
        expect(items.length, '分批核销场景必须至少包含两个订单商品行').toBeGreaterThanOrEqual(2);
        expect(items.every((item) => item.orderId === context.orderId)).toBe(true);
        context.orderItemId1 = Number(items[0].id);
        context.orderItemId2 = Number(items[1].id);
        context.orderItemQty1 = Number(items[0].qty);
        context.orderItemQty2 = Number(items[1].qty);
        context.refundAmount = String(items[0].salePrice);
        context.deliveryStationId = Number(items[0].deliveryStationId);

        const loaderToken = privileged.tokens.get('loader')!;
        const deliveryStationStep = resolveStep(step('discover-delivery-station'), context);
        const deliveryStation = await assertSandboxResponse(await requestStep(
            request, deliveryStationStep, { Authorization: `Bearer ${loaderToken}` }
        ), deliveryStationStep, expectedBaseUrl);
        expect(deliveryStation.id).toBe(context.deliveryStationId);
        expect(deliveryStation.stationId).toBe(context.stationId);
        context.deliveryId = Number(deliveryStation.deliveryId);

        const deliveryStep = resolveStep(step('discover-delivery'), context);
        const delivery = await assertSandboxResponse(await requestStep(
            request, deliveryStep, { Authorization: `Bearer ${loaderToken}` }
        ), deliveryStep, expectedBaseUrl);
        expect(delivery.id).toBe(context.deliveryId);
        expect(delivery.driverAccountId).toBe(context.driverAccountId);
        context.outboundId = Number(delivery.outboundId);
        context.loadingId = Number(delivery.loadingId);

        const loadingStep = resolveStep(step('discover-loading'), context);
        const loading = await assertSandboxResponse(await requestStep(
            request, loadingStep, { Authorization: `Bearer ${loaderToken}` }
        ), loadingStep, expectedBaseUrl);
        expect(loading.id).toBe(context.loadingId);
        context.waveId = Number(loading.waveId);
        context.loadingRequiredQty = Number(loading.requiredQty);

        const listPicksStep = resolveStep(step('list-picks'), context);
        const picksResponse = await requestStep(
            request, listPicksStep, { Authorization: `Bearer ${privileged.tokens.get('picker')}` }
        );
        const picks = pageList(await assertSandboxResponse(picksResponse, listPicksStep, expectedBaseUrl));
        expect(picks, '本次履约波次必须只生成一个拣货任务').toHaveLength(1);
        context.pickId = Number(picks[0].id);
        context.pickRequiredQty = Number(picks[0].requiredQty);

        const completePickStep = resolveStep(step('complete-pick'), context);
        const completedPick = await assertSandboxResponse(await requestStep(
            request, completePickStep, { Authorization: `Bearer ${privileged.tokens.get('picker')}` }
        ), completePickStep, expectedBaseUrl);
        expect(completedPick.id).toBe(context.pickId);
        expect(completedPick.status).toBe(30);

        const listRechecksStep = resolveStep(step('list-rechecks'), context);
        let rechecks: any[] = [];
        await expect.poll(async () => {
            const response = await requestStep(request, listRechecksStep, { Authorization: `Bearer ${loaderToken}` });
            rechecks = pageList(await assertSandboxResponse(response, listRechecksStep, expectedBaseUrl))
                .filter((recheck) => Number(recheck.pickTaskId) === context.pickId);
            return rechecks.length;
        }, { message: '完成拣货后必须生成本次出库单的复检记录' }).toBe(1);
        context.recheckId = Number(rechecks[0].id);
        context.recheckRequiredQty = Number(rechecks[0].requiredQty);

        for (const name of ['complete-recheck', 'complete-loading', 'confirm-outbound'] as const) {
            const current = resolveStep(step(name), context);
            const token = privileged.tokens.get(current.actor)!;
            expect((current.data as any)?.accountId).toBeUndefined();
            const response = await requestStep(request, current, { Authorization: `Bearer ${token}` });
            const data = await assertSandboxResponse(response, current, expectedBaseUrl);
            expect(data.id).toBe(Number(current.path.split('/').at(-2)));
        }

        for (const name of ['start-delivery', 'arrive-station'] as const) {
            const current = resolveStep(step(name), context);
            expect((current.data as any)?.accountId).toBeUndefined();
            const data = await assertSandboxResponse(await requestStep(
                request, current, { Authorization: `Bearer ${privileged.tokens.get('driver')}` }
            ), current, expectedBaseUrl);
            expect(data.id).toBe(Number(current.path.split('/').at(-2)));
            if (name === 'arrive-station') expect(data.stationId).toBe(context.stationId);
        }

        const partialPickup = resolveStep(step('pickup-partial'), context);
        const partialPickupData = await assertSandboxResponse(await requestStep(
            request, partialPickup, { Authorization: `Bearer ${privileged.tokens.get('station')}` }
        ), partialPickup, expectedBaseUrl);
        expect(partialPickupData.orderId).toBe(context.orderId);
        expect(partialPickupData.id).toBe(context.orderItemId1);

        const partialStep = resolveStep(step('verify-order-partial'), context);
        const partial = await requestStep(request, partialStep, { Authorization: `Bearer ${buyerToken}` });
        const partialOrder = await assertSandboxResponse(partial, partialStep, expectedBaseUrl);
        expect(partialOrder.tradeStatus, '只核销部分商品行时订单必须保持已支付')
            .toBe(statusCode('ORDER_TRADE', 'PAID'));

        const completePickup = resolveStep(step('pickup-complete'), context);
        const completePickupData = await assertSandboxResponse(await requestStep(
            request, completePickup, { Authorization: `Bearer ${privileged.tokens.get('station')}` }
        ), completePickup, expectedBaseUrl);
        expect(completePickupData.orderId).toBe(context.orderId);
        expect(completePickupData.id).toBe(context.orderItemId2);

        await expect.poll(async () => {
            const completeStep = resolveStep(step('verify-order-complete'), context);
            const response = await requestStep(request, completeStep, { Authorization: `Bearer ${buyerToken}` });
            return (await assertSandboxResponse(response, completeStep, expectedBaseUrl)).tradeStatus;
        }, { message: '全部商品行核销后订单必须由领域状态机进入已完成' })
            .toBe(statusCode('ORDER_TRADE', 'COMPLETED'));

        await expect.poll(async () => {
            const splitStep = resolveStep(step('query-order-split'), context);
            const response = await requestStep(
                request, splitStep, { Authorization: `Bearer ${privileged.tokens.get('finance')}` }
            );
            const data = await assertSandboxResponse(response, splitStep, expectedBaseUrl);
            return pageList(data).filter((flow) => flow.orderId === context.orderId && flow.splitStatus === 30).length;
        }, { message: '必须查询到当前订单 ORDER_COMPLETED 事件生成的成功分账流水' }).toBeGreaterThan(0);

        const applyStep = resolveStep(step('apply-aftersale'), context);
        const afterSale = await assertSandboxResponse(await requestStep(
            request, applyStep, { Authorization: `Bearer ${buyerToken}` }
        ), applyStep, expectedBaseUrl);
        expect(afterSale.orderId).toBe(context.orderId);
        context.afterSaleId = Number(afterSale.id);

        for (const name of ['approve-aftersale', 'request-refund'] as const) {
            const current = resolveStep(step(name), context);
            const data = await assertSandboxResponse(await requestStep(
                request, current, { Authorization: `Bearer ${privileged.tokens.get('aftersale')}` }
            ), current, expectedBaseUrl);
            expect(data.id).toBe(context.afterSaleId);
            expect(data.orderId).toBe(context.orderId);
            if (name === 'request-refund') {
                context.refundNo = String(data.currentRefundNo);
                expect(context.refundNo).toMatch(/^RF[-_A-Za-z0-9]+$/);
            }
        }

        await expect.poll(async () => {
            const queryStep = resolveStep(step('query-refund'), context);
            validateRefundCorrelation(queryStep.params);
            const response = await requestStep(
                request, queryStep, { Authorization: `Bearer ${privileged.tokens.get('aftersale')}` }
            );
            const refunds = pageList(await assertSandboxResponse(response, queryStep, expectedBaseUrl))
                .filter((refund) => refund.afterSaleId === context.afterSaleId
                && refund.orderId === context.orderId && refund.refundNo === context.refundNo
                && refund.refundStatus === 30);
            return refunds.length;
        }, { message: '正式 REFUND_REQUESTED 链路必须产生当前售后单的成功退款' }).toBe(1);

        await expect.poll(async () => {
            const verifyStep = resolveStep(step('verify-aftersale-refunded'), context);
            const response = await requestStep(request, verifyStep, { Authorization: `Bearer ${buyerToken}` });
            const data = await assertSandboxResponse(response, verifyStep, expectedBaseUrl);
            expect(data.orderId).toBe(context.orderId);
            return data.status;
        }, { message: 'REFUND_SUCCESS 必须回写当前售后单' }).toBe(40);
    });
});
