<script setup>
import { ref, watch } from 'vue'
import AppCard from '../ui/AppCard.vue'
import BaseButton from '../ui/BaseButton.vue'
import BaseInput from '../ui/BaseInput.vue'
import AppNotice from '../ui/AppNotice.vue'
import PaginationControl from '../ui/PaginationControl.vue'
import LinkItem from './LinkItem.vue'
const props = defineProps({ links: Array, pagination: Object, query: String, loading: Boolean, error: String, offline: Boolean })
defineEmits(['search', 'page', 'retry'])
const search = ref(props.query)
watch(() => props.query, (value) => { search.value = value })
</script>
<template>
  <section class="history" aria-labelledby="history-title">
    <div class="history-heading"><div><p class="eyebrow">ALL IN ONE PLACE</p><h2 id="history-title">Your link collection <span class="count">{{ pagination.totalElements }}</span></h2></div><form role="search" @submit.prevent="$emit('search', search)"><BaseInput id="search" v-model="search" label="Filter destination URLs" hide-label type="search" maxlength="4096" placeholder="Search destination URLs…" /><BaseButton type="submit" variant="secondary" :disabled="offline || loading">Search</BaseButton></form></div>
    <AppCard class="collection" :aria-busy="loading">
      <p v-if="loading" class="list-status" role="status">Loading your links…</p>
      <AppNotice v-else-if="error" tone="error">{{ error }} <BaseButton variant="secondary" :disabled="offline" @click="$emit('retry')">Retry</BaseButton></AppNotice>
      <template v-else><ul v-if="links.length" class="link-list"><LinkItem v-for="link in links" :key="link.code" :link="link" /></ul><p v-else class="list-status" role="status">{{ offline ? 'Reconnect to load your links.' : query ? 'No matching links. Try another destination URL.' : 'A fresh start. Shorten your first link above.' }}</p></template>
      <PaginationControl :pagination="pagination" :disabled="offline || loading" @change="$emit('page', $event)" />
    </AppCard>
    <p class="collection-note">Shared workspace · All links created on this instance appear here.</p>
  </section>
</template>
