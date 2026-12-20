import { afterEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { ref } from 'vue'
import LinksView from '../../src/views/LinksView.vue'
import { onlineKey } from '../../src/composables/keys'

let wrapper
const API = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1').replace(/\/$/, '')
afterEach(() => wrapper?.unmount())
function openWorkspace() {
  wrapper = mount(LinksView, { global: { provide: { [onlineKey]: ref(true) } } })
}

describe('Vue workspace with a real running API (no mocked HTTP)', () => {
  it('creates, displays, searches and resolves a real link', async () => {
    await fetch(`${API}/links`, { signal: new AbortController().signal })
    openWorkspace()
    const marker = crypto.randomUUID()
    const destination = `https://example.com/assessment/${marker}?source=vue#details`
    await wrapper.get('#original-url').setValue(destination)
    await wrapper.get('#shorten-form').trigger('submit')
    await vi.waitFor(() => expect(wrapper.find('.result a').exists(), wrapper.text()).toBe(true), { timeout: 10000 })
    const shortUrl = wrapper.get('.result a').attributes('href')
    expect(shortUrl).toMatch(/\/r\/[A-Za-z0-9]{8}$/)
    const redirect = await fetch(shortUrl, { redirect: 'manual' })
    expect(redirect.status).toBe(302)
    expect(redirect.headers.get('Location')).toBe(destination)
    await vi.waitFor(() => expect(wrapper.find('.link-row').exists()).toBe(true))
    await wrapper.get('#search').setValue(marker)
    await wrapper.get('form[role="search"]').trigger('submit')
    await vi.waitFor(() => {
      expect(wrapper.findAll('.link-row')).toHaveLength(1)
      expect(wrapper.get('.destination').text()).toBe(destination)
    })
  })

  it('shows backend field validation without losing entered text', async () => {
    openWorkspace()
    await wrapper.get('#original-url').setValue('javascript:alert(1)')
    // Synthetic submission deliberately bypasses native input validation to exercise the server.
    await wrapper.get('#shorten-form').trigger('submit')
    await vi.waitFor(() => expect(wrapper.find('#original-url-error').exists(), wrapper.text()).toBe(true))
    expect(wrapper.get('#original-url').element.value).toBe('javascript:alert(1)')
    expect(wrapper.get('#original-url').attributes('aria-invalid')).toBe('true')
  })

  it('gets the configured frontend CORS origin from the real server', async () => {
    const response = await fetch(`${API}/links`, {
      method: 'OPTIONS',
      headers: { Origin: 'http://localhost:5173', 'Access-Control-Request-Method': 'POST', 'Access-Control-Request-Headers': 'content-type,idempotency-key' },
    })
    expect(response.status).toBe(200)
    expect(response.headers.get('Access-Control-Allow-Origin')).toBe('http://localhost:5173')
  })
})
