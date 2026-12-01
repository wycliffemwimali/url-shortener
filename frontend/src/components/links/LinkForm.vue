<script setup>
import { ref } from 'vue'
import AppCard from '../ui/AppCard.vue'
import BaseInput from '../ui/BaseInput.vue'
import BaseButton from '../ui/BaseButton.vue'
import AppNotice from '../ui/AppNotice.vue'
import CopyLinkButton from '../ui/CopyLinkButton.vue'
defineProps({ busy: Boolean, offline: Boolean, error: String, result: Object })
defineEmits(['submit'])
const url = ref('')
</script>
<template>
  <AppCard class="create-card" aria-labelledby="create-title">
    <div class="card-heading"><span class="step" aria-hidden="true">↗</span><div><h2 id="create-title">Make it a little shorter</h2><p>Your next great link starts here.</p></div></div>
    <form id="shorten-form" @submit.prevent="$emit('submit', url)">
      <div class="input-row"><BaseInput id="original-url" v-model="url" label="Destination URL" type="url" required maxlength="4096" autocomplete="url" placeholder="https://example.com/something-worth-sharing" :disabled="busy" hint="Paste a full link beginning with https:// or http://" /><BaseButton type="submit" :busy="busy" :disabled="offline">{{ busy ? 'Shortening…' : 'Shorten link ↗' }}</BaseButton></div>
    </form>
    <AppNotice v-if="error" tone="error">{{ error }}</AppNotice>
    <div v-if="result" class="result" role="status"><div><span class="result-label">YOUR LITTLE LINK IS READY</span><a :href="result.shortUrl" target="_blank" rel="noopener noreferrer">{{ result.shortUrl }}</a></div><CopyLinkButton :url="result.shortUrl" /></div>
  </AppCard>
</template>
