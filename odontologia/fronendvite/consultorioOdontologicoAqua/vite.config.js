import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Solo para desarrollo: permite abrir el dev server por un túnel (cloudflared)
// desde el celular. Arrancando con VITE_API_URL=/api, las llamadas a la API
// pasan por este proxy al backend local, así un solo link sirve para todo.
export default defineConfig({
  plugins: [react()],
  server: {
    allowedHosts: ['.trycloudflare.com'],
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        configure: (proxy) => {
          // El backend no conoce el origen del túnel: lo sacamos para que CORS no lo rechace
          proxy.on('proxyReq', (proxyReq) => proxyReq.removeHeader('origin'))
        },
      },
    },
  },
})
