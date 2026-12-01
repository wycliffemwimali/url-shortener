<script setup>
import { provide } from 'vue'
import { useConnectivity } from '../composables/useConnectivity'
import { onlineKey } from '../composables/keys'
import AppNotice from '../components/ui/AppNotice.vue'
import PwaControls from '../components/pwa/PwaControls.vue'
const { online } = useConnectivity()
provide(onlineKey, online)
</script>
<template>
  <div class="shell"><a class="skip-link" href="#main">Skip to content</a>
    <header><a class="brand" href="/" aria-label="Little Link home"><span class="brand-icon" aria-hidden="true">↗</span>little<span>link</span></a><span class="badge">SMALL LINKS. BIG POSSIBILITIES.</span></header>
    <PwaControls />
    <AppNotice v-if="!online">You’re offline. Reconnect to shorten, search, or open links. Already loaded links remain visible.</AppNotice>
    <main id="main"><slot /></main>
    <footer><span>A little less URL. A little more possibility.</span><span>Install from your browser menu to keep Little Link handy.</span></footer>
  </div>
</template>
