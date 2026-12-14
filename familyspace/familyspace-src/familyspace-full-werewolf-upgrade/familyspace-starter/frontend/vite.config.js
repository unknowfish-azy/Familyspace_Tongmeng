import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  define: {
    global: 'globalThis'
  },
  optimizeDeps: {
    include: ['sockjs-client', '@stomp/stompjs', 'lodash-es', 'element-plus']
  },
  server: {
    host: '0.0.0.0',
    port: 5173,
    // 固定公网域名 / Cloudflare Tunnel / 手机访问统一允许，避免 blocked host
    allowedHosts: 'all',
    proxy: {
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true
      },
      '/uploads': {
        target: 'http://localhost:8081',
        changeOrigin: true
      },
      '/ws': {
        target: 'http://localhost:8081',
        ws: true,
        changeOrigin: true
      }
    }
  }
})
