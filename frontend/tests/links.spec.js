import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { defineComponent, ref } from 'vue'
import { mount, flushPromises } from '@vue/test-utils'
import { useLinks } from '../src/composables/useLinks'
import { linksApi } from '../src/services/links'
import LinkForm from '../src/components/domain/links/LinkForm.vue'
import CopyLinkButton from '../src/components/common/CopyLinkButton.vue'

vi.mock('../src/services/links', () => ({ linksApi: { list: vi.fn(), create: vi.fn() } }))
const emptyPage = { data: [], pagination: { page: 0, size: 5, totalElements: 0, totalPages: 0, hasNext: false } }
const link = { code: 'abc123', originalUrl: 'https://example.com/long', shortUrl: 'https://sho.rt/r/abc123', createdAt: '2026-12-01T10:00:00Z' }
let wrapper
beforeEach(() => { linksApi.list.mockReset().mockResolvedValue(emptyPage); linksApi.create.mockReset() })
afterEach(() => wrapper?.unmount())
function harness(isOnline = true) {
  let state
  const online = ref(isOnline)
  wrapper = mount(defineComponent({ setup() { state = useLinks(online); return () => null } }))
  return { state, online }
}

describe('link operations', () => {
  it('reuses the idempotency key after failure, then uses a fresh key after success', async () => {
    const { state } = harness()
    await flushPromises()
    linksApi.create.mockRejectedValueOnce(new Error('Network interrupted')).mockResolvedValue(link)
    await state.create(link.originalUrl)
    expect(state.createError.value).toBe('Network interrupted')
    await state.create(link.originalUrl)
    const calls = linksApi.create.mock.calls
    expect(calls[0][1]).toBe(calls[1][1])
    expect(state.createdLink.value).toEqual(link)
    await state.create(link.originalUrl)
    expect(calls[2][1]).not.toBe(calls[1][1])
  })

  it('does not let an older search overwrite newer results', async () => {
    const { state } = harness()
    await flushPromises()
    let finishOld
    linksApi.list.mockImplementationOnce(() => new Promise(resolve => { finishOld = resolve }))
    const old = state.search('old')
    linksApi.list.mockResolvedValueOnce({ ...emptyPage, data: [link] })
    await state.search('new')
    finishOld(emptyPage)
    await old
    expect(state.links.value).toEqual([link])
    expect(state.query.value).toBe('new')
    expect(linksApi.list.mock.calls[1][1].aborted).toBe(true)
  })

  it('avoids offline requests and refreshes on reconnection', async () => {
    const { state, online } = harness(false)
    await flushPromises()
    await state.create(link.originalUrl)
    expect(linksApi.list).not.toHaveBeenCalled()
    expect(linksApi.create).not.toHaveBeenCalled()
    online.value = true
    await flushPromises()
    expect(linksApi.list).toHaveBeenCalledTimes(1)
  })

  it('keeps creation success separate from a list refresh error', async () => {
    const { state } = harness()
    await flushPromises()
    linksApi.create.mockResolvedValue(link)
    linksApi.list.mockRejectedValue(new Error('Could not load collection'))
    await state.create(link.originalUrl)
    expect(state.createdLink.value).toEqual(link)
    expect(state.createError.value).toBe('')
    expect(state.error.value).toBe('Could not load collection')
  })
})

describe('shared components', () => {
  it('submits through the form and disables creation offline', async () => {
    wrapper = mount(LinkForm)
    await wrapper.get('input').setValue(link.originalUrl)
    await wrapper.get('form').trigger('submit')
    expect(wrapper.emitted('submit')[0]).toEqual([link.originalUrl])
    expect(wrapper.get('button').attributes('type')).toBe('submit')
    await wrapper.setProps({ offline: true })
    expect(wrapper.get('button').attributes('disabled')).toBeDefined()
  })

  it('offers a manual fallback when clipboard access is denied', async () => {
    Object.defineProperty(navigator, 'clipboard', { configurable: true, value: { writeText: vi.fn().mockRejectedValue(new Error('Denied')) } })
    wrapper = mount(CopyLinkButton, { props: { url: link.shortUrl } })
    await wrapper.get('button').trigger('click')
    await flushPromises()
    expect(wrapper.get('[role="status"]').text()).toContain('manually')
  })
})
