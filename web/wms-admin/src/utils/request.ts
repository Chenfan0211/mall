import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { useSessionStore } from '@/store/session';

interface ApiResult<T> {
    code: string;
    message: string;
    data: T;
}

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';
const REFRESH_TOKEN_KEY = 'mall_wms_admin_refresh_token';
let refreshPromise: Promise<string> | null = null;

async function refreshToken() {
    if (refreshPromise) return refreshPromise;
    const refresh = localStorage.getItem(REFRESH_TOKEN_KEY);
    if (!refresh) throw new Error('登录已过期');
    refreshPromise = fetch(`${API_BASE_URL}/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken: refresh })
    }).then(async (response) => {
        const result = await response.json() as ApiResult<{ accessToken?: string; refreshToken?: string }>;
        const token = result.data?.accessToken;
        if (!response.ok || result.code !== '0' || !token) throw new Error(result.message || '登录已过期');
        const sessionStore = useSessionStore();
        sessionStore.token = token;
        localStorage.setItem('mall_wms_admin_token', token);
        if (result.data?.refreshToken) localStorage.setItem(REFRESH_TOKEN_KEY, result.data.refreshToken);
        return token;
    }).finally(() => { refreshPromise = null; });
    return refreshPromise;
}

export async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
    const sessionStore = useSessionStore();
    const headers = new Headers(options.headers);
    headers.set('Content-Type', 'application/json');
    if (sessionStore.token) {
        headers.set('Authorization', `Bearer ${sessionStore.token}`);
    }

    let response = await fetch(`${API_BASE_URL}${path}`, {
        ...options,
        headers
    });
    if (response.status === 401 && !/\/auth\//i.test(path)) {
        try {
            const token = await refreshToken();
            headers.set('Authorization', `Bearer ${token}`);
            response = await fetch(`${API_BASE_URL}${path}`, { ...options, headers });
        } catch {
            useSessionStore().clearSession();
            if (window.location.pathname !== '/login') window.location.assign('/login');
            throw new Error('登录已过期');
        }
    }
    if (!response.ok) {
        ElMessage.error(`请求失败：${response.status}`);
        throw new Error(`HTTP ${response.status}`);
    }

    const result = (await response.json()) as ApiResult<T>;
    if (result.code !== '0') {
        ElMessage.error(result.message || '业务处理失败');
        throw new Error(result.message || 'Business error');
    }

    return result.data;
}
