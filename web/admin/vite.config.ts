import { fileURLToPath, URL } from 'node:url';
import vue from '@vitejs/plugin-vue';
import { defineConfig } from 'vite';

export default defineConfig({
    base: process.env.VITE_PUBLIC_BASE || '/',
    plugins: [vue()],
    resolve: {
        alias: {
            '@': fileURLToPath(new URL('./src', import.meta.url))
        }
    },
    server: {
        port: 5173,
        proxy: {
            // 联调默认指向实验机 nginx(:80)，由其转发 /api → mall-gateway:18000。
            // 本地起网关时用 VITE_PROXY_TARGET=http://localhost:18000 覆盖即可。
            '/api': {
                target: process.env.VITE_PROXY_TARGET || 'http://192.168.28.242',
                changeOrigin: true
            },
            // 商品图片等静态资源同样走实验机 nginx，避免跨域被浏览器 ORB 拦截
            '/static': {
                target: process.env.VITE_STATIC_TARGET || 'http://192.168.28.242',
                changeOrigin: true
            }
        }
    }
});
