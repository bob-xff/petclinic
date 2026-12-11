import { defineConfig } from 'vite'
import uniPluginPkg from '@dcloudio/vite-plugin-uni'

const uniPlugin = typeof uniPluginPkg === 'function' 
  ? uniPluginPkg 
  : (typeof uniPluginPkg.default === 'function' ? uniPluginPkg.default : uniPluginPkg.default?.default || uniPluginPkg)

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [
    uniPlugin()
  ],
  css: {
    preprocessorOptions: {
      scss: {
        api: 'legacy'
      }
    }
  },
  server: {
    port: 5173,
    host: '0.0.0.0',
    strictPort: true,
    proxy: {
      '/api/v1': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/ws': {
        target: 'ws://localhost:8080',
        ws: true,
        changeOrigin: true
      }
    }
  }
})
