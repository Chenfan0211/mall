import { defineStore } from 'pinia';
import { getPermissionsByRole } from '@/mock/permission';

interface SessionState {
    token: string;
    username: string;
    portalCode: string;
    roleCode: string;
    permissions: string[];
}

const TOKEN_KEY = 'mall_admin_token';
const ROLE_KEY = 'mall_admin_role';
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
        // 刷新后从本地恢复权限码（真实登录的 authorities 亦持久化，避免 F5 回退到假数据映射）
        permissions: loadStoredPerms()
    }),
    actions: {
        // 假数据登录：按角色取本地权限码映射
        setSession(token: string, username: string, roleCode = 'PLATFORM_ADMIN') {
            this.token = token;
            this.username = username;
            this.roleCode = roleCode;
            localStorage.setItem(TOKEN_KEY, token);
            localStorage.setItem(ROLE_KEY, roleCode);
            this.loadPermissions();
            localStorage.setItem(PERM_KEY, JSON.stringify(this.permissions));
        },
        // 真实登录：直接使用后端下发的 authorities 作为权限码来源
        setRealSession(token: string, username: string, roleCode: string, authorities: string[]) {
            this.token = token;
            this.username = username;
            this.roleCode = roleCode || 'PLATFORM_ADMIN';
            localStorage.setItem(TOKEN_KEY, token);
            localStorage.setItem(ROLE_KEY, this.roleCode);
            this.permissions = authorities && authorities.length ? authorities : ['*'];
            localStorage.setItem(PERM_KEY, JSON.stringify(this.permissions));
        },
        // 加载当前角色权限码（假数据模式取本地映射；真实登录已在 setRealSession 写入 authorities）
        loadPermissions() {
            this.permissions = getPermissionsByRole(this.roleCode || 'PLATFORM_ADMIN');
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
            this.permissions = [];
            localStorage.removeItem(TOKEN_KEY);
            localStorage.removeItem(ROLE_KEY);
            localStorage.removeItem(PERM_KEY);
        }
    }
});
