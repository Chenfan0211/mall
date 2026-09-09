export function normalizeApiBaseUrl(baseUrl, usePathnameForAbsoluteUrl = false) {
    const normalized = String(baseUrl || '/api').replace(/\/+$/, '') || '/api';
    if (!usePathnameForAbsoluteUrl || !/^https?:\/\//i.test(normalized)) {
        return normalized;
    }
    try {
        return new URL(normalized).pathname.replace(/\/+$/, '') || '/api';
    } catch {
        return '/api';
    }
}

export function buildRequestUrlWithBase(baseUrl, url) {
    const path = url.startsWith('/') ? url : `/${url}`;
    const normalizedPath = /\/(?:api\/)?user$/i.test(baseUrl) && path.startsWith('/user/')
        ? path.slice('/user'.length)
        : path;
    return `${baseUrl}${normalizedPath}`;
}

export function buildAuthRequestUrl(baseUrl, url) {
    const normalizedBaseUrl = normalizeApiBaseUrl(baseUrl);
    return buildRequestUrlWithBase(normalizedBaseUrl.replace(/\/user$/i, '') || '/api', url);
}

export function buildApiFallbackBaseUrl(apiBaseUrl, rawApiBaseUrl) {
    if (!/\/user$/i.test(apiBaseUrl)) return '';
    if (apiBaseUrl === '/user') return '/api/user';
    try {
        const parsed = new URL(rawApiBaseUrl);
        if (/\/user\/?$/i.test(parsed.pathname)) return `${parsed.origin}/api/user`;
    } catch {
        return '';
    }
    return '';
}

export function buildRequestCandidates(apiBaseUrl, rawApiBaseUrl, url) {
    const urls = [buildRequestUrlWithBase(apiBaseUrl, url)];
    const fallbackBaseUrl = buildApiFallbackBaseUrl(apiBaseUrl, rawApiBaseUrl);
    if (fallbackBaseUrl) {
        const fallbackUrl = buildRequestUrlWithBase(fallbackBaseUrl, url);
        if (!urls.includes(fallbackUrl)) urls.push(fallbackUrl);
    }
    return urls;
}
