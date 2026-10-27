import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vitest/config'
import vue from '@vitejs/plugin-vue'
import tailwindcss from '@tailwindcss/vite'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

const elementThemePath = fileURLToPath(new URL('./src/styles/element.scss', import.meta.url)).replace(/\\/g, '/')

/** 后端地址：默认 8080，端口被占用时可用 VITE_PROXY_TARGET 覆盖 */
const proxyTarget = process.env.VITE_PROXY_TARGET ?? 'http://localhost:8080'

export default defineConfig({
  plugins: [
    vue(),
    tailwindcss(),
    AutoImport({
      imports: ['vue', 'vue-router', 'pinia'],
      resolvers: [ElementPlusResolver({ importStyle: 'sass' })],
      dts: 'src/types/auto-imports.d.ts',
    }),
    Components({
      resolvers: [ElementPlusResolver({ importStyle: 'sass' })],
      dts: 'src/types/components.d.ts',
    }),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  css: {
    preprocessorOptions: {
      scss: {
        additionalData: `@use "${elementThemePath}" as *;\n`,
      },
    },
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: proxyTarget,
        changeOrigin: true,
      },
    },
  },
  test: {
    environment: 'jsdom',
    globals: true,
    include: ['src/**/*.spec.ts'],
    // 内联转换 element-plus 较慢，放宽单测超时
    testTimeout: 20000,
    // 视图按需导入 Element Plus 的 sass 样式，测试环境需由 Vite 转换而非交给 Node 解析
    css: true,
    server: {
      deps: {
        inline: ['element-plus'],
      },
    },
    env: {
      VITE_API_BASE_URL: '/api',
      VITE_USE_MOCK: 'true',
      VITE_AUTH_ENABLED: 'false',
    },
  },
})
