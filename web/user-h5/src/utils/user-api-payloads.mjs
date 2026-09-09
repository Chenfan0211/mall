export function buildWechatLoginPayload(code, deviceIdempotentKey) {
    return { code, deviceIdempotentKey };
}

export function buildSandboxConfirmPayload(idempotentKey) {
    return { idempotentKey };
}
