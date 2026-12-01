import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { VitePWA } from 'vite-plugin-pwa'

export default defineConfig({
  plugins: [vue(), VitePWA({
    registerType: 'prompt',
    devOptions: { enabled: true, navigateFallbackAllowlist: [/^\/$/, /^\/index\.html$/] },
    manifest: {
      id: '/', name: 'Little Link — URL Shortener', short_name: 'Little Link',
      description: 'Create and share simple short links.',
      start_url: '/', scope: '/', display: 'standalone',
      theme_color: '#214d3b', background_color: '#f6f8f4',
      icons: [
        { src: '/icons/icon-192.png', sizes: '192x192', type: 'image/png' },
        { src: '/icons/icon-512.png', sizes: '512x512', type: 'image/png' },
        { src: '/icons/maskable-512.png', sizes: '512x512', type: 'image/png', purpose: 'maskable' },
      ],
    },
    workbox: {
      globPatterns: ['**/*.{js,css,html,png,svg,ico}'],
      // Only the application root is an offline navigation. API and redirect routes
      // must always reach Spring Boot, never the SPA shell or a stale cached result.
      navigateFallbackAllowlist: [/^\/$/, /^\/index\.html$/],
      cleanupOutdatedCaches: true,
    },
  })],
  server: { proxy: { '/api': 'http://localhost:8080', '/r': 'http://localhost:8080' } },
  preview: { proxy: { '/api': 'http://localhost:8080', '/r': 'http://localhost:8080' } },
  test: { environment: 'jsdom', restoreMocks: true },
})
