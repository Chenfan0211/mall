/** @typedef {'sandbox' | 'prod'} ChannelMode */

/**
 * Unknown values must always use the real-channel-safe path.
 * @param {unknown} value
 * @returns {ChannelMode}
 */
export function resolveChannelMode(value) {
    return String(value || '').trim().toLowerCase() === 'sandbox' ? 'sandbox' : 'prod';
}

export function resolveAuthoritativePaymentStatus(payNo, payment, order) {
    if (!payNo || !payment || !order) return 'processing';
    return Number(payment.tradeStatus) === 30
        && Number(order.tradeStatus) === 20
        && Number(order.payStatus) === 30
        ? 'success'
        : 'processing';
}

/**
 * @param {{ mode: unknown, sandboxAlias?: unknown, requestWechatCode: () => Promise<string> }} options
 */
export async function getLoginCode(options) {
    if (resolveChannelMode(options.mode) === 'sandbox') {
        const alias = String(options.sandboxAlias || 'buyer-a').trim();
        return alias || 'buyer-a';
    }
    return options.requestWechatCode();
}

/**
 * @param {{
 *   mode: unknown,
 *   paymentEnabled: boolean,
 *   orderId: number,
 *   idempotentKey: string,
 *   createPrepay: (orderId: number, idempotentKey: string) => Promise<{ payNo: string }>,
 *   confirmSandbox: (orderId: number, payNo: string, idempotentKey: string) => Promise<unknown>,
 *   requestPayment: (prepay: { payNo: string }) => Promise<unknown>,
 *   queryPayment: (orderId: number, payNo: string) => Promise<{ tradeStatus?: number, environmentMode?: string }>,
 *   queryOrder: (orderId: number) => Promise<{ tradeStatus?: number, payStatus?: number }>
 * }} options
 */
export async function runPaymentFlow(options) {
    const mode = resolveChannelMode(options.mode);
    if (mode === 'prod' && options.paymentEnabled !== true) {
        return { status: 'disabled', message: '真实支付渠道未启用' };
    }

    const prepay = await options.createPrepay(options.orderId, options.idempotentKey);
    if (!prepay?.payNo) {
        throw new Error('支付单号为空');
    }
    if (mode === 'sandbox') {
        await options.confirmSandbox(options.orderId, prepay.payNo, options.idempotentKey);
    } else {
        await options.requestPayment(prepay);
    }

    const payment = await options.queryPayment(options.orderId, prepay.payNo);
    const paymentEnvironment = String(payment?.environmentMode || '').trim().toUpperCase();
    if (paymentEnvironment !== mode.toUpperCase()) {
        throw new Error('支付环境不匹配，请刷新应用后重试');
    }
    const order = await options.queryOrder(options.orderId);
    return {
        status: resolveAuthoritativePaymentStatus(prepay.payNo, payment, order) === 'success' ? 'success' : 'pending',
        payNo: prepay.payNo
    };
}
