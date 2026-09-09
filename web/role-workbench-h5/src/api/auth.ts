import { request } from '@/utils/request';
import type { RoleType } from '@/stores/role';

export interface LoginPayload {
    username: string;
    password: string;
    portalCode: string;
    roleType?: RoleType;
}

export interface LoginResult {
    accessToken?: string;
    token?: string;
    refreshToken?: string;
    account?: {
        id?: number;
        username?: string;
        mobile?: string;
        subjectType?: number;
        subjectId?: number;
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
    dataScopes?: Array<{
        scopeType?: number;
        scopeObjectId?: number;
    }>;
}

export function passwordLogin(payload: LoginPayload) {
    return request<LoginResult>('/auth/password-login', {
        method: 'POST',
        data: payload
    });
}
