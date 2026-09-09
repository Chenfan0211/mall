import {
    buildAuthRequestUrl,
    buildRequestCandidates,
    normalizeApiBaseUrl
} from './api-url.mjs';

interface ApiResult<T> {
    code: string | number;
    message: string;
    data: T;
}

const DEFAULT_API_BASE_URL = '/api';
const RAW_API_BASE_URL = String(import.meta.env.VITE_API_BASE_URL || DEFAULT_API_BASE_URL).replace(/\/+$/, '');
const API_BASE_URL = normalizeApiBaseUrl(
    RAW_API_BASE_URL,
    import.meta.env.DEV && typeof window !== 'undefined'
);
const TOKEN_KEY = 'mall_user_h5_token';
const REFRESH_TOKEN_KEY = 'mall_user_h5_refresh_token';

interface MallRequestOptions extends Omit<UniApp.RequestOptions, 'url' | 'data'> {
    data?: UniApp.RequestOptions['data'];
    body?: UniApp.RequestOptions['data'];
    silent?: boolean;
}

/** 用户主体必须来自 Token；兼容旧页面调用时丢弃客户端 userId。 */
function stripClientIdentity(value: unknown): unknown {
    if (Array.isArray(value)) {
        return value.map(stripClientIdentity);
    }
    if (value && typeof value === 'object') {
        return Object.fromEntries(
            Object.entries(value as Record<string, unknown>)
                .filter(([key]) => key !== 'userId')
                .map(([key, item]) => [key, stripClientIdentity(item)])
        );
    }
    return value;
}

export function getToken() {
    return uni.getStorageSync(TOKEN_KEY) as string;
}

export function setToken(token: string) {
    uni.setStorageSync(TOKEN_KEY, token);
}

async function refreshToken() {
    const refresh = uni.getStorageSync(REFRESH_TOKEN_KEY) as string;
    if (!refresh) throw new Error('登录已过期');
    return new Promise<string>((resolve, reject) => {
        uni.request({
            url: buildAuthRequestUrl(RAW_API_BASE_URL, '/auth/refresh'),
            method: 'POST',
            data: { refreshToken: refresh },
            header: { 'Content-Type': 'application/json' },
            success(response) {
                const body = response.data as ApiResult<{ accessToken?: string; refreshToken?: string }>;
                const token = body?.data?.accessToken;
                if (response.statusCode < 200 || response.statusCode >= 300 || String(body?.code) !== '0' || !token) {
                    reject(new Error(body?.message || '登录已过期'));
                    return;
                }
                setToken(token);
                if (body.data?.refreshToken) uni.setStorageSync(REFRESH_TOKEN_KEY, body.data.refreshToken);
                resolve(token);
            },
            fail: reject
        });
    });
}

export function buildUserApiRequestUrl(url: string) {
    return buildRequestCandidates(API_BASE_URL, RAW_API_BASE_URL, url)[0];
}

export function request<T>(url: string, options: MallRequestOptions = {}): Promise<T> {
    const { silent, body, ...requestOptions } = options;
    const requestUrls = buildRequestCandidates(API_BASE_URL, RAW_API_BASE_URL, url)
        .map((candidate) => candidate.replace(/([?&])userId=[^&]*&?/gi, '$1').replace(/[?&]$/, ''));
    const requestData = stripClientIdentity(requestOptions.data ?? body);
    return new Promise((resolve, reject) => {
        const attempt = (index: number, refreshed = false) => {
            const requestUrl = requestUrls[index];
            const canRetry = index < requestUrls.length - 1;
            uni.request({
                ...requestOptions,
                url: requestUrl,
                data: requestData,
                header: {
                    'Content-Type': 'application/json',
                    ...(getToken() ? { Authorization: `Bearer ${getToken()}` } : {}),
                    ...(requestOptions.header || {})
                },
                success(response) {
                    const result = response.data as ApiResult<T>;
                    if (response.statusCode < 200 || response.statusCode >= 300) {
                        if (response.statusCode === 401 && !refreshed && !/\/auth\//i.test(url)) {
                            refreshToken().then(() => attempt(index, true)).catch(() => {
                            uni.removeStorageSync(TOKEN_KEY);
                            uni.removeStorageSync(REFRESH_TOKEN_KEY);
                            uni.reLaunch({ url: '/pages/login/index' });
                            reject(new Error('登录已过期'));
                            });
                            return;
                        }
                        if (canRetry) {
                            attempt(index + 1);
                            return;
                        }
                        if (!silent) {
                            uni.showToast({ title: '网络请求失败', icon: 'none' });
                        }
                        reject(new Error(`HTTP ${response.statusCode}`));
                        return;
                    }
                    if (!result || typeof result !== 'object' || !('code' in result)) {
                        if (canRetry) {
                            attempt(index + 1);
                            return;
                        }
                        if (!silent) {
                            uni.showToast({ title: '接口返回格式错误', icon: 'none' });
                        }
                        reject(new Error(`Invalid API response from ${requestUrl}`));
                        return;
                    }
                    if (String(result.code) !== '0') {
                        if (!silent) {
                            uni.showToast({ title: result.message || '业务处理失败', icon: 'none' });
                        }
                        reject(new Error(result.message || 'Business error'));
                        return;
                    }
                    resolve(result.data);
                },
                fail(error) {
                    if (canRetry) {
                        attempt(index + 1);
                        return;
                    }
                    if (!silent) {
                        uni.showToast({ title: '网络不可用', icon: 'none' });
                    }
                    reject(error);
                }
            });
        };
        attempt(0);
    });
}
