import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    // 同时监听 IPv4/IPv6，localhost 与 127.0.0.1 都能访问
    host: true,
    port: 5173,
    // Windows 上原生 fs.watch 会因编辑器/安全软件锁定原子写入的临时目录而报
    // EBUSY 并导致 Vite 进程退出，这里改为轮询并忽略临时文件
    watch: {
      usePolling: true,
      interval: 300,
      ignored: ['**/.*.tmpdir/**', '**/*.tmp', '**/node_modules/**', '**/dist/**']
    },
    proxy: {
      '/api': {
        target: 'http://[::1]:8080',
        changeOrigin: true
      }
    }
  }
})

