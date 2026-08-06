import type { App, Directive } from 'vue';
import { useSessionStore } from '@/store/session';

// 按钮级权限指令：v-perm="'finance:withdraw:approve'"
// 无权限时直接从 DOM 移除元素（而非隐藏），避免用户通过样式绕过。
const perm: Directive<HTMLElement, string> = {
    mounted(el, binding) {
        const session = useSessionStore();
        if (binding.value && !session.hasPerm(binding.value)) {
            el.parentNode?.removeChild(el);
        }
    }
};

export function setupPermDirective(app: App) {
    app.directive('perm', perm);
}

export default perm;
