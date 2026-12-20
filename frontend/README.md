# Vue workspace

The only frontend implementation lives here. Vue 3, Vite, Lucide Vue and vite-plugin-pwa provide one focused link-creation/collection page.

```bash
npm ci
npm run dev           # http://localhost:5173
npm test              # isolated unit/component tests
npm run build         # production files in dist/
npm run pwa           # build + installable preview at http://localhost:4173
npm run test:integration  # requires the real backend on localhost:8080
```

Set `VITE_API_BASE_URL=http://localhost:8080/api/v1` in `.env.local` to change the backend. Requests go directly to that origin. Configure backend `APP_ALLOWED_ORIGINS` with the exact frontend origin. There is no proxy or mock-data fallback.

`layouts/` owns the shell; `views/` composes the workspace; `components/common/` owns reusable controls and PWA feedback; `components/domain/links/` owns link presentation; `composables/` owns state/cancellation/connectivity; `services/` owns HTTP and endpoint contracts; `assets/styles/` contains design tokens and responsive styles. App.vue stays small. One page does not need a router/store.

Production PWA requires HTTPS or localhost. On iOS, use Safari → Share → Add to Home Screen. Native install prompts are browser-dependent. The How to install control remains available when no prompt is supplied. Dev-mode PWA support is enabled for inspection, but full offline caching must be checked against the production build.

Sensitive API responses and redirects are not cached; writes are not queued. Reconnect to fetch or create links. Installation/updates use one composable and one shared component. No sensitive URLs are persisted in browser storage.

The live HTTP tests use a web-mode jsdom environment with Node's native fetch/AbortController pair. They exercise actual rendered component state and a real API, not browser layout, native installation or browser-enforced CORS. See the root verification document for those limitations.
