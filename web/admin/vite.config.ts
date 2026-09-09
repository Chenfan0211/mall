import { fileURLToPath, URL } from 'node:url';
import vue from '@vitejs/plugin-vue';
import Components from 'unplugin-vue-components/vite';
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers';
import { defineConfig } from 'vite';

function vendorChunk(id: string) {
    const normalizedId = id.replace(/\\/g, '/');
    if (!normalizedId.includes('/node_modules/')) return undefined;
    if (normalizedId.includes('/node_modules/zrender/')) return 'charts-renderer';
    if (normalizedId.includes('/node_modules/echarts/')) return 'charts';
    if (normalizedId.includes('/node_modules/@element-plus/icons-vue/') || normalizedId.includes('/node_modules/lucide-vue-next/')) return 'icons';
    if (
        normalizedId.includes('/node_modules/element-plus/es/hooks/')
        || normalizedId.includes('/node_modules/element-plus/es/utils/')
        || normalizedId.includes('/node_modules/element-plus/es/constants/')
        || normalizedId.includes('/node_modules/element-plus/es/tokens/')
    ) return 'element-plus-runtime';
    if (
        normalizedId.includes('/node_modules/vue/')
        || normalizedId.includes('/node_modules/@vue/')
        || normalizedId.includes('/node_modules/vue-router/')
        || normalizedId.includes('/node_modules/pinia/')
    ) return 'vue-vendor';
    return undefined;
}

export default defineConfig({
    base: process.env.VITE_PUBLIC_BASE || '/',
    plugins: [
        vue(),
        Components({
            dts: false,
            resolvers: [ElementPlusResolver()]
        })
    ],
    resolve: {
        alias: {
            '@': fileURLToPath(new URL('./src', import.meta.url))
        }
    },
    build: {
        rollupOptions: {
            onwarn(warning) {
                const warningId = warning.id?.replace(/\\/g, '/') || '';
                if (warning.code === 'INVALID_ANNOTATION' && warningId.includes('/node_modules/@vueuse/core/')) {
                    return;
                }
                throw new Error(`[ROLLUP_WARNING] ${warning.message}`);
            },
            output: {
                manualChunks: vendorChunk,
                onlyExplicitManualChunks: true
            }
        }
    },
    server: {
        port: 5173,
        proxy: {
            // 本地默认指向网关；部署环境通过 VITE_PROXY_TARGET 注入。
            '/api': {
                target: process.env.VITE_PROXY_TARGET || 'http://localhost:8888',
                changeOrigin: true
            },
            // 商品图片等静态资源默认走本地网关，部署环境通过 VITE_STATIC_TARGET 注入。
            '/static': {
                target: process.env.VITE_STATIC_TARGET || 'http://localhost:8888',
                changeOrigin: true
            }
        }
    }
});
