import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  build: {
    // Derlenen çıktı doğrudan Spring Boot'un static klasörüne gider → tek adres: http://localhost:8080
    outDir: '../backend/src/main/resources/static',
    emptyOutDir: true,
  },
  server: {
    port: 5173,
    // Geliştirme modunda /api istekleri çalışan Spring Boot'a yönlendirilir
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
