import { defineConfig } from 'vite'
import base from './vite.config.js'

export default defineConfig({
  ...base,
  test: { ...base.test, environment: './tests/integration/environment.js', include: ['tests/integration/*.spec.js'], testTimeout: 15000 },
})
