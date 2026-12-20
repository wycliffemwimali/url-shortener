<script setup>
import { provide } from 'vue'
import { Link2, Wifi, WifiOff } from '@lucide/vue'
import { useConnectivity } from '../composables/useConnectivity'
import { onlineKey } from '../composables/keys'
import AppNotice from '../components/common/AppNotice.vue'
import PwaControls from '../components/common/pwa/PwaControls.vue'
const { online } = useConnectivity()
provide(onlineKey, online)
</script>
<template>
  <div class="shell">
    <a class="skip-link" href="#main">Skip to content</a>
    <header class="app-header">
      <a class="brand" href="/" aria-label="Little Link home"><span class="brand-icon"><Link2 aria-hidden="true" /></span><span>Little Link<small>URL WORKSPACE</small></span></a>
      <div class="header-meta"><span class="demo-badge">Assessment prototype</span><span class="connection-status"><Wifi v-if="online" :size="15" aria-hidden="true" /><WifiOff v-else :size="15" aria-hidden="true" />{{ online ? 'Online' : 'Offline' }}</span></div>
    </header>
    <PwaControls />
    <AppNotice v-if="!online"><WifiOff :size="18" aria-hidden="true" />You’re offline. Reconnect to create, search, or open links. Already loaded links remain visible.</AppNotice>
    <main id="main"><slot /></main>
    <footer><span>Little Link · Digital Factory assessment prototype</span><span>Shared demo · No private customer data</span></footer>
  </div>
</template>
