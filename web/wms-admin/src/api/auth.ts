import { request } from '@/utils/request';

export interface LoginPayload {
    username: string;
    password: string;
    portalCode: string;
}

export interface LoginResult {
    accessToken?: string;
    token?: string;
    refreshToken?: string;
    account?: {
        id?: number;
        username?: string;
    };
    roles?: Array<{
        roleCode?: string;
        roleName?: string;
    }>;
    menus?: Array<{
        menuCode?: string;
        menuName?: string;
        routePath?: string;
    }>;
    authorities?: string[];
}

export function passwordLogin(payload: LoginPayload) {
    return request<LoginResult>('/auth/password-login', {
        method: 'POST',
        body: JSON.stringify(payload)
    });
}
