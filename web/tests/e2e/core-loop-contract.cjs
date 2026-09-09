const statusContracts = require('../../../mall-api/src/main/status/status-contracts.json');

const expectedSteps = [
    { name: 'browse-product', actor: 'buyer', method: 'GET', path: /^\/api\/user\/products\/[1-9]\d*$/ },
    { name: 'add-cart', actor: 'buyer', method: 'POST', path: /^\/api\/user\/cart\/items$/ },
    { name: 'submit-order', actor: 'buyer', method: 'POST', path: /^\/api\/user\/orders$/ },
    { name: 'create-payment', actor: 'buyer', method: 'POST', path: /^\/api\/user\/orders\/[1-9]\d*\/payments$/ },
    { name: 'sandbox-confirm-payment', actor: 'buyer', method: 'POST', path: /^\/api\/user\/orders\/[1-9]\d*\/payments\/PAY-[A-Za-z0-9-]+\/sandbox-confirm$/ },
    { name: 'query-payment', actor: 'buyer', method: 'GET', path: /^\/api\/user\/orders\/[1-9]\d*\/payments\/PAY-[A-Za-z0-9-]+$/ },
    { name: 'refresh-order-status', actor: 'buyer', method: 'GET', path: /^\/api\/user\/orders\/[1-9]\d*$/ },
    { name: 'list-order-items', actor: 'buyer', method: 'GET', path: /^\/api\/user\/orders\/items$/ },
    { name: 'discover-delivery-station', actor: 'loader', method: 'GET', path: /^\/api\/wms\/outbound\/delivery-stations\/[1-9]\d*$/ },
    { name: 'discover-delivery', actor: 'loader', method: 'GET', path: /^\/api\/wms\/outbound\/deliveries\/[1-9]\d*$/ },
    { name: 'discover-loading', actor: 'loader', method: 'GET', path: /^\/api\/wms\/outbound\/loading-orders\/[1-9]\d*$/ },
    { name: 'list-picks', actor: 'picker', method: 'GET', path: /^\/api\/wms\/outbound\/picks$/ },
    { name: 'complete-pick', actor: 'picker', method: 'POST', path: /^\/api\/wms\/outbound\/picks\/[1-9]\d*\/complete$/ },
    { name: 'list-rechecks', actor: 'loader', method: 'GET', path: /^\/api\/wms\/outbound\/rechecks$/ },
    { name: 'complete-recheck', actor: 'loader', method: 'POST', path: /^\/api\/wms\/outbound\/rechecks\/[1-9]\d*\/complete$/ },
    { name: 'complete-loading', actor: 'loader', method: 'POST', path: /^\/api\/wms\/outbound\/loading-orders\/[1-9]\d*\/complete$/ },
    { name: 'confirm-outbound', actor: 'loader', method: 'POST', path: /^\/api\/wms\/outbound\/orders\/[1-9]\d*\/confirm$/ },
    { name: 'start-delivery', actor: 'driver', method: 'POST', path: /^\/api\/wms\/outbound\/deliveries\/[1-9]\d*\/start$/ },
    { name: 'arrive-station', actor: 'driver', method: 'POST', path: /^\/api\/wms\/outbound\/delivery-stations\/[1-9]\d*\/arrive$/ },
    { name: 'pickup-partial', actor: 'station', method: 'POST', path: /^\/api\/station\/orders\/[1-9]\d*\/items\/[1-9]\d*\/pickup$/ },
    { name: 'verify-order-partial', actor: 'buyer', method: 'GET', path: /^\/api\/user\/orders\/[1-9]\d*$/ },
    { name: 'pickup-complete', actor: 'station', method: 'POST', path: /^\/api\/station\/orders\/[1-9]\d*\/items\/[1-9]\d*\/pickup$/ },
    { name: 'verify-order-complete', actor: 'buyer', method: 'GET', path: /^\/api\/user\/orders\/[1-9]\d*$/ },
    { name: 'query-order-split', actor: 'finance', method: 'GET', path: /^\/api\/finance\/commissions\/splits$/ },
    { name: 'apply-aftersale', actor: 'buyer', method: 'POST', path: /^\/api\/user\/after-sales$/ },
    { name: 'approve-aftersale', actor: 'aftersale', method: 'POST', path: /^\/api\/aftersale\/after-sales\/[1-9]\d*\/audit$/ },
    { name: 'request-refund', actor: 'aftersale', method: 'POST', path: /^\/api\/aftersale\/after-sales\/[1-9]\d*\/refund$/ },
    { name: 'query-refund', actor: 'aftersale', method: 'GET', path: /^\/api\/payment\/refunds$/ },
    { name: 'verify-aftersale-refunded', actor: 'buyer', method: 'GET', path: /^\/api\/user\/after-sales\/[1-9]\d*$/ }
];

const sandboxBaseUrl = new URL('https://sandbox-contract.invalid');

function statusCode(contractId, statusKey) {
    const contract = statusContracts.contracts.find((item) => item.id === contractId);
    const status = contract?.statuses.find((item) => item.key === statusKey);
    if (!status) {
        throw new Error(`Unknown status contract: ${contractId}.${statusKey}`);
    }
    return status.code;
}

function canonicalContractPath(path) {
    if (typeof path !== 'string' || !path.startsWith('/') || path.includes('?') || path.includes('#')) {
        throw new Error('Sandbox flow path must be an absolute canonical pathname without query or fragment');
    }
    for (const segment of path.split('/').slice(1)) {
        let decoded;
        try {
            decoded = decodeURIComponent(segment);
        } catch {
            throw new Error('Sandbox flow path contains malformed percent encoding');
        }
        if (!decoded || decoded === '.' || decoded === '..' || decoded.includes('/') || decoded.includes('\\')) {
            throw new Error('Sandbox flow path contains unsafe dot or encoded path segment');
        }
    }
    const parsed = new URL(path, sandboxBaseUrl);
    const canonical = `${parsed.pathname}${parsed.search}`;
    if (parsed.origin !== sandboxBaseUrl.origin || canonical !== path || parsed.hash) {
        throw new Error('Sandbox flow path must equal its controlled-base canonical pathname');
    }
    return canonical;
}

function validateContractPath(stepName, path) {
    const expected = expectedSteps.find((item) => item.name === stepName);
    const canonical = canonicalContractPath(path);
    if (!expected || !expected.path.test(canonical)) {
        throw new Error(`${stepName} path is not an allowed Sandbox flow endpoint`);
    }
    return canonical;
}

function validateRefundCorrelation(params) {
    if (!params || !Number.isInteger(Number(params.afterSaleId)) || Number(params.afterSaleId) <= 0) {
        throw new Error('query-refund requires afterSaleId');
    }
    if (!Number.isInteger(Number(params.orderId)) || Number(params.orderId) <= 0) {
        throw new Error('query-refund requires orderId');
    }
    if (typeof params.refundNo !== 'string' || !/^RF[-_A-Za-z0-9]+$/.test(params.refundNo)) {
        throw new Error('query-refund requires refundNo');
    }
    return {
        afterSaleId: Number(params.afterSaleId),
        orderId: Number(params.orderId),
        refundNo: params.refundNo
    };
}

function responsePath(responseUrl) {
    const url = new URL(responseUrl);
    return `${url.pathname}${url.search}`;
}

function parseE2EBaseUrl(value) {
    if (typeof value !== 'string' || !value.trim()) {
        throw new Error('E2E_BASE_URL is required');
    }
    let baseUrl;
    try {
        baseUrl = new URL(value);
    } catch {
        throw new Error('E2E_BASE_URL must be an absolute http(s) URL');
    }
    if (!['http:', 'https:'].includes(baseUrl.protocol) || baseUrl.pathname !== '/' || baseUrl.search || baseUrl.hash
        || baseUrl.username || baseUrl.password) {
        throw new Error('E2E_BASE_URL must be an http(s) origin without path, query, fragment, or credentials');
    }
    return baseUrl;
}

function expectedBaseUrl(value) {
    return value instanceof URL ? parseE2EBaseUrl(value.href) : parseE2EBaseUrl(value);
}

function assertResponseMatchesContractPath(responseUrl, contractPath, baseUrlValue, expectedMethod, actualMethod) {
    const baseUrl = expectedBaseUrl(baseUrlValue);
    const actualUrl = new URL(responseUrl);
    if (actualUrl.origin !== baseUrl.origin) {
        throw new Error(`Sandbox flow response origin mismatch: expected ${baseUrl.origin}, received ${actualUrl.origin}`);
    }
    if (actualMethod !== expectedMethod) {
        throw new Error(`Sandbox flow response method mismatch: expected ${expectedMethod}, received ${actualMethod}`);
    }
    const actualPath = `${actualUrl.pathname}${actualUrl.search}`;
    if (actualPath !== contractPath) {
        throw new Error(`Sandbox flow response path mismatch: expected ${contractPath}, received ${actualPath}`);
    }
    return actualPath;
}

function isResponseForContract(responseUrl, contractPath, baseUrlValue, expectedMethod, actualMethod) {
    try {
        assertResponseMatchesContractPath(responseUrl, contractPath, baseUrlValue, expectedMethod, actualMethod);
        return true;
    } catch {
        return false;
    }
}

function hasServerSandboxAudit(result) {
    if (!result || typeof result !== 'object' || Array.isArray(result)
        || !result.data || typeof result.data !== 'object' || Array.isArray(result.data)) {
        return false;
    }
    if (result.data.environmentMode === 'SANDBOX') {
        return true;
    }
    return Array.isArray(result.data.list) && result.data.list.length > 0
        && result.data.list.every((item) => item && typeof item === 'object' && !Array.isArray(item)
            && item.environmentMode === 'SANDBOX');
}

function requestOptionsForContractStep(step) {
    return {
        method: step.method,
        data: step.data,
        params: step.params
    };
}

module.exports = {
    assertResponseMatchesContractPath,
    expectedSteps,
    hasServerSandboxAudit,
    isResponseForContract,
    parseE2EBaseUrl,
    requestOptionsForContractStep,
    responsePath,
    statusCode,
    validateContractPath,
    validateRefundCorrelation
};
