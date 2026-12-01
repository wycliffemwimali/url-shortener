# Little Link frontend

Vue 3 + Vite + vite-plugin-pwa. This is the only frontend source; Maven copies the production build into the Spring Boot jar.

## Development

Requires Node 22.12+ and npm. Start Spring Boot on port 8080, then:

```sh
cd frontend
npm ci
npm run dev
```

Vite proxies `/api` and `/r` to Spring Boot. The development manifest and service worker are enabled for install testing. Use the production preview below to verify full offline caching; development assets rely on the Vite server.

## Install locally

```sh
cd frontend
npm run pwa
```

Open **http://localhost:4173** in Chrome or Edge, then use **Install app** when offered. **How to install** stays available if the browser does not emit an install prompt. Keep Spring Boot running on port 8080 for API calls.

On a phone, `localhost` means the phone itself. Accessing the computer through an HTTP LAN address is not sufficient for PWA installation: host the app over HTTPS instead. Installation is managed by the browser; this project does not produce an APK or desktop installer.

## Production and PWA verification

From the repository root:

```sh
npm ci --prefix frontend
npm run test --prefix frontend
npm run build --prefix frontend
mvn clean test package
java -jar target/apa-assesment-0.0.1-SNAPSHOT.jar
```

Open localhost:8080. Production hosting must use HTTPS. Configure backend `APP_BASE_URL` to the public origin. To preview the production frontend separately, run `npm run preview` in this directory with the backend running.

After the first successful online visit, the service worker caches the application shell and bundled assets. It never caches API responses or redirects. Offline users can load the shell and copy links already in memory, but cannot create or fetch links. Reloading offline does not restore the collection. The app refreshes its collection when connectivity returns. Browser connectivity is a hint; network failures still show retryable errors.

Install through the browser’s menu, or the Install app button when the browser provides an install prompt. On iOS, use Share → Add to Home Screen. Installation support and prompts vary by browser. Updates show a prompt; choosing Update now reloads the page, so finish entering a URL first.

Manual production checks:

1. Create a link, copy it, open it, filter the collection, and navigate pages.
2. Inspect the manifest and service worker in browser developer tools; install the app.
3. Reload after service-worker activation, then switch offline and reload the root page. The shell should open with an offline notice and disabled network actions.
4. Confirm `/api/v1/links` and `/r/{code}` never return the cached HTML shell.
5. Go online and check automatic collection refresh.
6. Deploy another build and reload; accept the update prompt and check the new version.

## Structure and reuse

```text
src/
  layouts/AppLayout.vue       # branding, connectivity, PWA controls, content slot
  views/LinksView.vue         # composes the feature and wires events
  components/
    ui/                      # shared button, input, card, notice, copy, pagination
    links/                   # form, collection, item
    pwa/PwaControls.vue       # install and update lifecycle
  composables/               # request state, retries, cancellation, connectivity
  services/                  # one HTTP client and one versioned links API
  assets/main.css            # shared styling and responsive layout
```

Presentational components receive props and emit events; `useLinks` owns feature state. `AppLayout` provides a single connectivity ref. `services/http.js` handles API errors centrally. The view does not call fetch directly. Both link results and collection rows reuse `CopyLinkButton`. DTO field names match the existing backend API.

A router and global store are unnecessary for this one-screen application. Add them when navigation or cross-feature state requires them. Do not hand-edit `dist` or duplicate the Vue source in Spring’s resources directory.
# url-shortener
