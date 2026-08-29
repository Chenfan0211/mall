import { defineStore } from 'pinia';

interface SessionState {
    token: string;
    accountId: number;
    username: string;
    portalCode: string;
    roleCode: string;
    permissions: string[];
}

const TOKEN_KEY = 'mall_wms_admin_token';
const REFRESH_TOKEN_KEY = 'mall_wms_admin_refresh_token';
const ROLE_KEY = 'mall_wms_admin_role';
const PERMISSIONS_KEY = 'mall_wms_admin_permissions';

export const useSessionStore = defineStore('session', {
    state: (): SessionState => ({
        token: localStorage.getItem(TOKEN_KEY) || '',
        accountId: Number(localStorage.getItem('mall_wms_admin_account_id') || 0),
        username: '',
        portalCode: 'wms-admin',
        roleCode: localStorage.getItem(ROLE_KEY) || '',
        permissions: JSON.parse(localStorage.getItem(PERMISSIONS_KEY) || '[]') as string[]
    }),
    actions: {
        setSession(token: string, username: string, roleCode: string, permissions: string[], accountId = 0, refreshToken = '') {
            this.token = token;
            this.accountId = accountId;
            this.username = username;
            this.roleCode = roleCode;
            localStorage.setItem(TOKEN_KEY, token);
            if (refreshToken) localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken);
            localStorage.setItem('mall_wms_admin_account_id', String(accountId));
            localStorage.setItem(ROLE_KEY, roleCode);
            localStorage.setItem(PERMISSIONS_KEY, JSON.stringify(permissions));
            this.permissions = permissions;
        },
        // 是否具备某权限码：无码=公开；'*' 通配=全量；否则精确匹配
        hasPerm(code?: string): boolean {
            if (!code) return true;
            if (this.permissions.includes('*')) return true;
            return this.permissions.includes(code);
        },
        clearSession() {
            this.token = '';
            this.accountId = 0;
            this.username = '';
            this.roleCode = '';
            this.permissions = [];
            localStorage.removeItem(TOKEN_KEY);
            localStorage.removeItem(REFRESH_TOKEN_KEY);
            localStorage.removeItem('mall_wms_admin_account_id');
            localStorage.removeItem(ROLE_KEY);
            localStorage.removeItem(PERMISSIONS_KEY);
        }
    }
});
