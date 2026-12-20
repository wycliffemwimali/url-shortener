<script setup>
import { Copy } from '@lucide/vue'
import { onUnmounted, ref } from 'vue'
import BaseButton from './BaseButton.vue'
const props = defineProps({ url: { type: String, required: true } })
const message = ref('')
let timer
async function copy() {
  try { await navigator.clipboard.writeText(props.url); message.value = 'Copied!' }
  catch { message.value = 'Select the link to copy it manually.' }
  clearTimeout(timer)
  timer = setTimeout(() => { message.value = '' }, 4000)
}
onUnmounted(() => clearTimeout(timer))
</script>
<template><span class="copy-control"><BaseButton variant="secondary" :aria-label="`Copy ${url}`" @click="copy"><Copy :size="15" aria-hidden="true" />Copy link</BaseButton><span v-if="message" class="copy-feedback" role="status">{{ message }}</span></span></template>
