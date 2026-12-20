#!/usr/bin/env python3
"""Run real local HTTP checks against an isolated temporary database; never touches user data."""
import json
import os
from pathlib import Path
import signal
import socket
import subprocess
import tempfile
import time
import urllib.error
import urllib.request
import uuid

ROOT = Path(__file__).resolve().parents[1]


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def free_port():
    with socket.socket() as server:
        server.bind(('127.0.0.1', 0))
        return server.getsockname()[1]


def request(url, method='GET', data=None, headers=None):
    headers = dict(headers or {})
    if data is not None:
        headers['Content-Type'] = 'application/json'
        data = json.dumps(data).encode()
    req = urllib.request.Request(url, data=data, method=method, headers=headers)
    try:
        response = urllib.request.build_opener(NoRedirect).open(req, timeout=5)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        return response.status, response.headers, response.read()


def wait_ready(url, process):
    for _ in range(150):
        if process.poll() is not None:
            raise RuntimeError('Application exited before readiness; inspect smoke logs.')
        try:
            if request(url)[0] == 200:
                return
        except (OSError, urllib.error.URLError):
            pass
        time.sleep(.3)
    raise RuntimeError(f'Readiness timed out: {url}')


def stop(process):
    if process and process.poll() is None:
        os.killpg(process.pid, signal.SIGTERM)
        try:
            process.wait(timeout=15)
        except subprocess.TimeoutExpired:
            os.killpg(process.pid, signal.SIGKILL)
            process.wait(timeout=5)


def main():
    jar = ROOT / 'backend/target/little-link-1.0.0.jar'
    assert jar.exists(), 'Build the backend jar first.'
    assert (ROOT / 'frontend/dist/sw.js').exists(), 'Build the frontend first.'
    folder = Path(tempfile.mkdtemp(prefix='little-link-smoke-'))
    api_port, frontend_port = free_port(), free_port()
    api = f'http://127.0.0.1:{api_port}'
    frontend = f'http://127.0.0.1:{frontend_port}'
    env = {**os.environ, 'SERVER_PORT': str(api_port), 'SERVER_ADDRESS': '127.0.0.1',
           'APP_BASE_URL': api, 'DATABASE_URL': f'jdbc:h2:file:{folder}/links',
           'DATABASE_USERNAME': 'sa', 'DATABASE_PASSWORD': '', 'SPRING_PROFILES_ACTIVE': 'dev',
           'FLYWAY_BASELINE_ON_MIGRATE': 'false',
           'APP_ALLOWED_ORIGINS': f'http://localhost:5173,http://localhost:4173,{frontend}'}
    backend = preview = None
    checks = []
    def passed(name):
        checks.append(name)
        print(f'PASS: {name}', flush=True)
    with (folder / 'backend.log').open('w') as backend_log, (folder / 'frontend.log').open('w') as frontend_log:
        def start_backend():
            return subprocess.Popen(['java', '-jar', str(jar)], cwd=ROOT / 'backend', env=env,
                                    stdout=backend_log, stderr=subprocess.STDOUT, start_new_session=True)
        try:
            backend = start_backend()
            wait_ready(api + '/actuator/health', backend)
            assert json.loads(request(api + '/actuator/health')[2]) == {'status': 'UP'}
            passed('backend startup, Flyway migrations, JPA validation and restricted health')
            key = str(uuid.uuid4())
            destination = 'https://example.com/assessment/long-destination?source=smoke#details'
            status, headers, payload = request(api + '/api/v1/links', 'POST', {'originalUrl': destination}, {'Idempotency-Key': key, 'X-Correlation-ID': 'assessment-smoke'})
            created = json.loads(payload)
            assert status == 201 and headers['Location'].endswith(created['code'])
            assert headers['X-Correlation-ID'] == 'assessment-smoke' and headers['Cache-Control'] == 'no-store'
            assert request(created['shortUrl'])[0] == 302
            assert request(created['shortUrl'])[1]['Location'] == destination
            passed('create, correlation, cache prevention and exact redirect')
            replay = request(api + '/api/v1/links', 'POST', {'originalUrl': destination}, {'Idempotency-Key': key})
            assert replay[0] == 200 and json.loads(replay[2]) == created
            assert request(api + '/api/v1/links', 'POST', {'originalUrl': 'https://example.com/other'}, {'Idempotency-Key': key})[0] == 409
            invalid = request(api + '/api/v1/links', 'POST', {'originalUrl': 'javascript:alert(1)'})
            assert invalid[0] == 400 and 'originalUrl' in json.loads(invalid[2])['fieldErrors']
            assert request(api + '/r/missing-code')[0] == 404
            assert request(api + '/actuator/env')[0] == 404
            passed('idempotent replay, conflict, invalid URL, missing link and hidden actuator endpoints')
            page = json.loads(request(api + '/api/v1/links?q=long-destination&size=1&fields=code,shortUrl&sort=createdAt,desc')[2])
            assert page['pagination']['totalElements'] == 1 and set(page['data'][0]) == {'code', 'shortUrl'}
            passed('database search, pagination, sorting and field selection')
            for origin, expected in [(frontend, 200), ('https://untrusted.example', 403)]:
                cors = request(api + '/api/v1/links', 'OPTIONS', headers={'Origin': origin, 'Access-Control-Request-Method': 'POST', 'Access-Control-Request-Headers': 'content-type,idempotency-key'})
                assert cors[0] == expected
                if expected == 200:
                    assert cors[1]['Access-Control-Allow-Origin'] == origin
            passed('direct frontend-origin CORS allowlist')
            preview = subprocess.Popen(['npm', 'run', 'preview', '--', '--host', '127.0.0.1', '--port', str(frontend_port), '--strictPort'],
                                       cwd=ROOT / 'frontend', stdout=frontend_log, stderr=subprocess.STDOUT, start_new_session=True)
            wait_ready(frontend, preview)
            assert b'id="app"' in request(frontend)[2]
            manifest = json.loads(request(frontend + '/manifest.webmanifest')[2])
            assert manifest['display'] == 'standalone' and manifest['scope'] == '/'
            for icon in manifest['icons']:
                png = request(frontend + icon['src'])[2]
                assert png[:8] == b'\x89PNG\r\n\x1a\n'
                width = int.from_bytes(png[16:20], 'big')
                height = int.from_bytes(png[20:24], 'big')
                assert icon['sizes'] == f'{width}x{height}'
            worker = request(frontend + '/sw.js')[2].decode()
            assert 'precacheAndRoute' in worker and 'allowlist' in worker
            passed('frontend production server, manifest, actual PNG dimensions and service-worker assets')
            result = subprocess.run(['npm', 'run', 'test:integration'], cwd=ROOT / 'frontend',
                                    env={**os.environ, 'VITE_API_BASE_URL': api + '/api/v1'}, timeout=60)
            assert result.returncode == 0, 'Live Vue/API integration failed.'
            passed('Vue component workflow against real HTTP API (jsdom, not browser rendering)')
            stop(backend)
            backend = start_backend()
            wait_ready(api + '/actuator/health', backend)
            persisted = request(api + '/api/v1/links/' + created['code'])
            assert persisted[0] == 200 and json.loads(persisted[2]) == created
            assert request(created['shortUrl'])[1]['Location'] == destination
            passed('process restart preserves links and exact redirect destination')
            report = {'checks': checks, 'result': 'PASS', 'browser_install_and_offline': 'NOT VERIFIED', 'log_directory': str(folder)}
            (folder / 'result.json').write_text(json.dumps(report, indent=2) + '\n')
            print(f'Evidence: {folder}/result.json', flush=True)
        finally:
            stop(preview)
            stop(backend)
            print(f'Smoke logs: {folder}', flush=True)


if __name__ == '__main__':
    main()
