export type ChannelMode = 'sandbox' | 'prod';

export interface PaymentPrepay {
    payNo: string;
    timeStamp?: string;
    nonceStr?: string;
    packageValue?: string;
    signType?: string;
    paySign?: string;
}

export function resolveChannelMode(value: unknown): ChannelMode;

export function resolveAuthoritativePaymentStatus(
    payNo: string | undefined,
    payment: { tradeStatus?: number } | undefined,
    order: { tradeStatus?: number; payStatus?: number } | undefined
): 'success' | 'processing';

export function getLoginCode(options: {
    mode: unknown;
    sandboxAlias?: unknown;
    requestWechatCode: () => Promise<string>;
}): Promise<string>;

export function runPaymentFlow(options: {
    mode: unknown;
    paymentEnabled: boolean;
    orderId: number;
    idempotentKey: string;
    createPrepay: (orderId: number, idempotentKey: string) => Promise<PaymentPrepay>;
    confirmSandbox: (orderId: number, payNo: string, idempotentKey: string) => Promise<unknown>;
    requestPayment: (prepay: PaymentPrepay) => Promise<unknown>;
    queryPayment: (orderId: number, payNo: string) => Promise<{ tradeStatus?: number }>;
    queryOrder: (orderId: number) => Promise<{ tradeStatus?: number; payStatus?: number }>;
}): Promise<{ status: 'success' | 'pending'; payNo: string } | { status: 'disabled'; message: string }>;
