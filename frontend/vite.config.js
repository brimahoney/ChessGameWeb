import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  define: {
    global: 'globalThis',
  },
  server: {
    port: 5173,
    // Let Vite serve pages through GitHub Codespaces' forwarded-port addresses
    allowedHosts: ['.app.github.dev'],
    proxy: {
      // Forward API and WebSocket calls to the Spring Boot backend
      '/api':  { target: 'http://localhost:8080', changeOrigin: true },
      '/ws':   { target: 'http://localhost:8080', changeOrigin: true, ws: true },
    },
  },
});
