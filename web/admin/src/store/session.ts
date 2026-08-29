import { defineStore } from 'pinia';
interface SessionState {
    token: string;
    username: string;
    portalCode: string;
    roleCode: string;
    roleName: string;
    permissions: string[];
}

const TOKEN_KEY = 'mall_admin_token';
const REFRESH_TOKEN_KEY = 'mall_admin_refresh_token';
const ROLE_KEY = 'mall_admin_role';
const ROLE_NAME_KEY = 'mall_admin_role_name';
const PERM_KEY = 'mall_admin_perms';

function loadStoredPerms(): string[] {
    try {
        const raw = localStorage.getItem(PERM_KEY);
        return raw ? (JSON.parse(raw) as string[]) : [];
    } catch {
        return [];
    }
}

export const useSessionStore = defineStore('session', {
    state: (): SessionState => ({
        token: localStorage.getItem(TOKEN_KEY) || '',
        username: '',
        portalCode: 'admin',
        roleCode: localStorage.getItem(ROLE_KEY) || '',
        roleName: localStorage.getItem(ROLE_NAME_KEY) || '',
        permissions: loadStoredPerms()
    }),
    actions: {
        setSession(token: string, username: string, roleCode: string, roleName: string, authorities: string[], refreshToken = '') {
            this.token = token;
            this.username = username;
            this.roleCode = roleCode || 'PLATFORM_ADMIN';
            this.roleName = roleName || this.roleCode;
            localStorage.setItem(TOKEN_KEY, token);
            if (refreshToken) localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken);
            localStorage.setItem(ROLE_KEY, this.roleCode);
            localStorage.setItem(ROLE_NAME_KEY, this.roleName);
            this.permissions = authorities || [];
            localStorage.setItem(PERM_KEY, JSON.stringify(this.permissions));
        },
        // 是否具备某权限码：无码=公开；'*' 通配=全量；精确匹配或前缀匹配
        // 前缀匹配用于兼容后端更细粒度的 authority（如菜单码 operation:dashboard 由 operation:dashboard:view 满足）
        hasPerm(code?: string): boolean {
            if (!code) return true;
            if (this.permissions.includes('*')) return true;
            if (this.permissions.includes(code)) return true;
            return this.permissions.some((p) => p.startsWith(code + ':'));
        },
        clearSession() {
            this.token = '';
            this.username = '';
            this.roleCode = '';
            this.roleName = '';
            this.permissions = [];
            localStorage.removeItem(TOKEN_KEY);
            localStorage.removeItem(REFRESH_TOKEN_KEY);
            localStorage.removeItem(ROLE_KEY);
            localStorage.removeItem(ROLE_NAME_KEY);
            localStorage.removeItem(PERM_KEY);
        }
    }
});
