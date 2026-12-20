<script setup>
import { onUnmounted, ref, watch } from 'vue'
import { ArrowUpRight, Link2, CheckCircle2 } from '@lucide/vue'
import AppCard from '../../common/AppCard.vue'
import BaseInput from '../../common/BaseInput.vue'
import BaseButton from '../../common/BaseButton.vue'
import AppNotice from '../../common/AppNotice.vue'
import CopyLinkButton from '../../common/CopyLinkButton.vue'
const props = defineProps({ busy: Boolean, offline: Boolean, error: String, fieldErrors: Object, correlationId: String, result: Object })
defineEmits(['submit'])
const url = ref('')
const dirty = ref(false)
watch(url, () => { dirty.value = Boolean(url.value.trim()) })
watch(() => props.result, (value) => { if (value) dirty.value = false })
function beforeUnload(event) {
  if (dirty.value) { event.preventDefault(); event.returnValue = '' }
}
watch(dirty, (value) => {
  if (value) window.addEventListener('beforeunload', beforeUnload)
  else window.removeEventListener('beforeunload', beforeUnload)
})
onUnmounted(() => window.removeEventListener('beforeunload', beforeUnload))
</script>
<template>
  <AppCard class="create-card" aria-labelledby="create-title">
    <div class="card-heading">
      <span class="step"><Link2 aria-hidden="true" /></span>
      <div><h2 id="create-title">Create a short link</h2><p>One destination. A simpler way to share it.</p></div>
    </div>
    <form id="shorten-form" @submit.prevent="$emit('submit', url)">
      <div class="input-row">
        <BaseInput id="original-url" v-model="url" label="Destination URL *" type="url" required maxlength="4096" autocomplete="url" placeholder="https://example.com/something-worth-sharing" :disabled="busy" :error="fieldErrors?.originalUrl" hint="Use a full https:// or http:// address. Avoid confidential or signed links in this shared demo." />
        <BaseButton type="submit" :busy="busy" :disabled="offline">{{ busy ? 'Creating…' : 'Create short link' }}<ArrowUpRight :size="18" aria-hidden="true" /></BaseButton>
      </div>
    </form>
    <AppNotice v-if="error" tone="error"><div>{{ error }}<small v-if="correlationId" class="support-reference">Support reference: {{ correlationId }}</small></div></AppNotice>
    <div v-if="result" class="result" role="status">
      <div><span class="result-label"><CheckCircle2 :size="14" aria-hidden="true" />READY TO SHARE</span><a :href="result.shortUrl" target="_blank" rel="noopener noreferrer">{{ result.shortUrl }}</a></div>
      <CopyLinkButton :url="result.shortUrl" />
    </div>
  </AppCard>
</template>
