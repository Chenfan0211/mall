interface ApiResult<T> {
    code: string | number;
    message: string;
    data: T;
}

export type WarehouseRequestOptions = UniApp.RequestOptions & {
    silent?: boolean;
};

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';
const TOKEN_KEY = 'mall_warehouse_h5_token';
const REFRESH_TOKEN_KEY = 'mall_warehouse_h5_refresh_token';
let refreshPromise: Promise<string> | null = null;

export function getToken() {
    return uni.getStorageSync(TOKEN_KEY) as string;
}

export function setToken(token: string) {
    uni.setStorageSync(TOKEN_KEY, token);
}

export function clearToken() {
    uni.removeStorageSync(TOKEN_KEY);
    uni.removeStorageSync(REFRESH_TOKEN_KEY);
}

function refreshToken() {
    if (refreshPromise) return refreshPromise;
    const refresh = uni.getStorageSync(REFRESH_TOKEN_KEY) as string;
    if (!refresh) return Promise.reject(new Error('登录已过期'));
    refreshPromise = new Promise<string>((resolve, reject) => {
        uni.request({
            url: `${API_BASE_URL}/auth/refresh`,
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
    }).finally(() => { refreshPromise = null; });
    return refreshPromise;
}

export function request<T>(url: string, options: WarehouseRequestOptions = {}): Promise<T> {
    const { silent, ...requestOptions } = options;
    return new Promise((resolve, reject) => {
        const attempt = (refreshed = false) => uni.request({
            ...requestOptions,
            url: `${API_BASE_URL}${url}`,
            timeout: requestOptions.timeout ?? 10000,
            header: {
                'Content-Type': 'application/json',
                ...(getToken() ? { Authorization: `Bearer ${getToken()}` } : {}),
                ...(requestOptions.header || {})
            },
            success(response) {
                const result = response.data as ApiResult<T>;
                if (response.statusCode < 200 || response.statusCode >= 300) {
                    if (response.statusCode === 401 && !refreshed && !/\/auth\//i.test(url)) {
                        refreshToken().then(() => attempt(true)).catch(() => {
                            clearToken();
                            uni.reLaunch({ url: '/pages/login/index' });
                            reject(new Error('登录已过期'));
                        });
                        return;
                    }
                    if (!silent) uni.showToast({ title: '网络请求失败', icon: 'none' });
                    reject(new Error(`HTTP ${response.statusCode}`));
                    return;
                }
                if (String(result.code) !== '0') {
                    if (!silent) uni.showToast({ title: result.message || '业务处理失败', icon: 'none' });
                    reject(new Error(result.message || 'Business error'));
                    return;
                }
                resolve(result.data);
            },
            fail(error) {
                if (!silent) uni.showToast({ title: '网络不可用', icon: 'none' });
                reject(error);
            }
        });
        attempt();
    });
}
