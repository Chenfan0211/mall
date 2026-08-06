import { defineStore } from 'pinia';
import { getPermissionsByRole } from '@/mock/permission';

interface SessionState {
    token: string;
    username: string;
    portalCode: string;
    roleCode: string;
    permissions: string[];
}

const TOKEN_KEY = 'mall_wms_admin_token';
const ROLE_KEY = 'mall_wms_admin_role';

export const useSessionStore = defineStore('session', {
    state: (): SessionState => ({
        token: localStorage.getItem(TOKEN_KEY) || '',
        username: '',
        portalCode: 'wms-admin',
        roleCode: localStorage.getItem(ROLE_KEY) || '',
        permissions: []
    }),
    actions: {
        setSession(token: string, username: string, roleCode = 'WMS_SUPERVISOR') {
            this.token = token;
            this.username = username;
            this.roleCode = roleCode;
            localStorage.setItem(TOKEN_KEY, token);
            localStorage.setItem(ROLE_KEY, roleCode);
            this.loadPermissions();
        },
        // 加载当前角色权限码（假数据模式取本地映射；后端就绪后改为拉权限接口）
        loadPermissions() {
            this.permissions = getPermissionsByRole(this.roleCode || 'WMS_SUPERVISOR');
        },
        // 是否具备某权限码：无码=公开；'*' 通配=全量；否则精确匹配
        hasPerm(code?: string): boolean {
            if (!code) return true;
            if (this.permissions.includes('*')) return true;
            return this.permissions.includes(code);
        },
        clearSession() {
            this.token = '';
            this.username = '';
            this.roleCode = '';
            this.permissions = [];
            localStorage.removeItem(TOKEN_KEY);
            localStorage.removeItem(ROLE_KEY);
        }
    }
});
