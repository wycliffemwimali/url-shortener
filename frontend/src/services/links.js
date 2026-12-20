import { request } from './http'

export const linksApi = {
  create(originalUrl, key) {
    return request('/links', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Idempotency-Key': key },
      body: JSON.stringify({ originalUrl }),
    })
  },
  list({ page = 0, size = 5, q = '', sort = 'createdAt,desc' } = {}, signal) {
    const params = new URLSearchParams({ page, size, q, sort, fields: 'code,originalUrl,shortUrl,createdAt' })
    return request(`/links?${params}`, { signal })
  },
}
