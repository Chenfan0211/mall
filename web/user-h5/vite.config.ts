import { fileURLToPath, URL } from 'node:url';
import type { ServerResponse } from 'node:http';
import uni from '@dcloudio/vite-plugin-uni';
import { defineConfig } from 'vite';

const uniPlugin = typeof uni === 'function' ? uni : uni.default;
const USER_H5_API_TARGET = process.env.VITE_USER_H5_PROXY_TARGET || 'http://localhost:8888';

function writeProxyFailure(res: ServerResponse) {
    if (res.headersSent || res.destroyed) {
        return;
    }
    res.writeHead(502, {
        'Content-Type': 'application/json;charset=utf-8'
    });
    res.end(JSON.stringify({
        code: 502,
        message: 'Gateway unavailable',
        data: null
    }));
}

export default defineConfig({
    base: process.env.VITE_PUBLIC_BASE || '/',
    plugins: [uniPlugin()],
    resolve: {
        alias: {
            '@': fileURLToPath(new URL('./src', import.meta.url))
        }
    },
    server: {
        host: '127.0.0.1',
        port: 5175,
        proxy: {
            '/api': {
                target: USER_H5_API_TARGET,
                changeOrigin: true,
                configure(proxy) {
                    proxy.on('error', (_error, _req, res) => writeProxyFailure(res as ServerResponse));
                }
            },
            '/user': {
                target: USER_H5_API_TARGET,
                changeOrigin: true,
                rewrite: (path) => path.replace(/^\/user(?=\/|$)/, '/api/user'),
                configure(proxy) {
                    proxy.on('error', (_error, _req, res) => writeProxyFailure(res as ServerResponse));
                }
            }
        }
    }
});
