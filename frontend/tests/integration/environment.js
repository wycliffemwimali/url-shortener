import { builtinEnvironments } from 'vitest/environments'

export default {
  name: 'jsdom-live-http',
  transformMode: 'web',
  async setup(global, options) {
    // jsdom supplies the DOM; Node's native fetch requires its own AbortSignal class.
    // Keep real network I/O and cancellation together without mocking either.
    const NativeAbortController = global.AbortController
    const NativeAbortSignal = global.AbortSignal
    const environment = await builtinEnvironments.jsdom.setup(global, options)
    global.AbortController = NativeAbortController
    global.AbortSignal = NativeAbortSignal
    return environment
  },
}
