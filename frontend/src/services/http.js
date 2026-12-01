export class ApiError extends Error {
  constructor(message, status) { super(message); this.name = 'ApiError'; this.status = status }
}

export async function request(path, options = {}) {
  const response = await fetch(`/api/v1${path}`, { ...options, cache: 'no-store' })
  const body = await response.json().catch(() => null)
  if (!response.ok) throw new ApiError(body?.detail || `Request failed (${response.status}). Please try again.`, response.status)
  if (!body) throw new ApiError('The server returned an unexpected response. Please try again.', response.status)
  return body
}
