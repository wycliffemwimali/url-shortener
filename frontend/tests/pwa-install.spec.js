import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { defineComponent } from 'vue'
import { mount } from '@vue/test-utils'
import { usePwaInstall } from '../src/composables/usePwaInstall'

let wrapper
let media
beforeEach(() => {
  media = { matches: false, addEventListener: vi.fn(), removeEventListener: vi.fn() }
  vi.stubGlobal('matchMedia', () => media)
  vi.stubGlobal('isSecureContext', true)
})
afterEach(() => { wrapper?.unmount(); vi.unstubAllGlobals() })
function harness() {
  let state
  wrapper = mount(defineComponent({ setup() { state = usePwaInstall(); return () => null } }))
  return state
}
function installEvent(outcome = 'accepted') {
  const event = new Event('beforeinstallprompt', { cancelable: true })
  event.prompt = vi.fn().mockResolvedValue(undefined)
  event.userChoice = Promise.resolve({ outcome })
  window.dispatchEvent(event)
  return event
}

describe('PWA installation', () => {
  it('shows help when a native install prompt is unavailable', async () => {
    const state = harness()
    await state.install()
    expect(state.helpVisible.value).toBe(true)
  })
  it('invokes a captured browser prompt only once', async () => {
    const state = harness()
    const event = installEvent()
    expect(event.defaultPrevented).toBe(true)
    await state.install()
    await state.install()
    expect(event.prompt).toHaveBeenCalledTimes(1)
    // Acceptance alone is not proof of completed installation.
    expect(state.installed.value).toBe(false)
    window.dispatchEvent(new Event('appinstalled'))
    expect(state.installed.value).toBe(true)
    expect(state.helpVisible.value).toBe(false)
  })
  it('offers help after a dismissed prompt', async () => {
    const state = harness()
    installEvent('dismissed')
    await state.install()
    expect(state.message.value).toContain('cancelled')
    expect(state.helpVisible.value).toBe(true)
  })
  it('recognizes standalone launch and insecure origins', () => {
    media.matches = true
    vi.stubGlobal('isSecureContext', false)
    const state = harness()
    expect(state.installed.value).toBe(true)
    expect(state.secure).toBe(false)
  })
  it('cleans up browser event listeners', () => {
    const state = harness()
    wrapper.unmount()
    installEvent()
    expect(state.prompt.value).toBe(null)
    expect(media.removeEventListener).toHaveBeenCalledWith('change', expect.any(Function))
  })
})
