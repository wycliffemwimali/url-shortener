<script setup>
import { ref } from 'vue'
import { useRegisterSW } from 'virtual:pwa-register/vue'
import { usePwaInstall } from '../../composables/usePwaInstall'
import BaseButton from '../ui/BaseButton.vue'
import AppNotice from '../ui/AppNotice.vue'
const { prompt, installed, busy, helpVisible, message, secure, install } = usePwaInstall()
const registrationError = ref('')
const { needRefresh, updateServiceWorker } = useRegisterSW({
  onRegisterError() { registrationError.value = 'Offline support is unavailable. Check your connection and reload the page.' },
})
async function update() {
  try { await updateServiceWorker(true) }
  catch { message.value = 'Could not update. Reconnect and try again.' }
}
</script>
<template>
  <div class="pwa-controls">
    <span v-if="installed" role="status">App installed ✓</span>
    <BaseButton v-else variant="secondary" :busy="busy" @click="install">{{ prompt ? 'Install app ↗' : 'How to install' }}</BaseButton>
  </div>
  <AppNotice v-if="helpVisible">
    <div class="install-help">
      <strong>Install Little Link on your device</strong>
      <p v-if="!secure">Installation needs a secure connection. Open this app using HTTPS, or localhost on this computer. An HTTP address on your local network will not work.</p>
      <ul>
        <li><strong>Chrome or Edge:</strong> use the install icon in the address bar or the browser menu’s install option, when available.</li>
        <li><strong>iPhone or iPad:</strong> open in Safari, tap Share, then Add to Home Screen.</li>
        <li><strong>Mac Safari:</strong> choose File → Add to Dock, when available.</li>
      </ul>
      <p>If installation is not available in your browser, try Chrome or Edge. If already installed, open Little Link from your apps. This app installs through the browser; there is no APK or installer file to download.</p>
      <BaseButton variant="secondary" @click="helpVisible = false">Close instructions</BaseButton>
    </div>
  </AppNotice>
  <AppNotice v-if="needRefresh">A new version is ready. Updating reloads this page.<BaseButton variant="secondary" @click="update">Update now</BaseButton><BaseButton variant="secondary" @click="needRefresh = false">Later</BaseButton></AppNotice>
  <AppNotice v-if="registrationError" tone="error">{{ registrationError }} <BaseButton variant="secondary" @click="registrationError = ''">Dismiss</BaseButton></AppNotice>
  <AppNotice v-if="message">{{ message }} <BaseButton variant="secondary" @click="message = ''">Dismiss</BaseButton></AppNotice>
</template>
