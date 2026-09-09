export function buildWechatLoginPayload(code: string, deviceIdempotentKey: string): {
    code: string;
    deviceIdempotentKey: string;
};

export function buildSandboxConfirmPayload(idempotentKey: string): {
    idempotentKey: string;
};
