import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The proxy forwards /api calls to Spring Boot, so no CORS trouble in development.
export default defineConfig({
  plugins: [react()],
  server: { port: 5173, proxy: { '/api': 'http://localhost:8080', '/uploads': 'http://localhost:8080' } },
  test: { environment: 'jsdom', setupFiles: './src/setupTests.js', globals: true },
});
