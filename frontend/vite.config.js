import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
    proxy: {
      '/auth':      { target: 'http://localhost:8080', changeOrigin: true },
      '/stocks':    { target: 'http://localhost:8080', changeOrigin: true },
      '/compare':   { target: 'http://localhost:8080', changeOrigin: true },
      '/portfolio': { target: 'http://localhost:8080', changeOrigin: true },
      '/ai':        { target: 'http://localhost:8080', changeOrigin: true },
      '/valuation': { target: 'http://localhost:8080', changeOrigin: true },
    },
  },
});
