import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// In dev, proxy /api to the backend (host :8088). In the Docker image, nginx proxies /api instead.
export default defineConfig({
  plugins: [vue()],
  server: {
    host: true,
    port: 5174,
    proxy: {
      '/api': { target: process.env.WUKONG_API || 'http://localhost:8088', changeOrigin: true },
      '/actuator': { target: process.env.WUKONG_API || 'http://localhost:8088', changeOrigin: true },
    },
  },
})
