<script setup>
import { ref, watch } from 'vue'
import { Search, RotateCcw, FolderOpen } from '@lucide/vue'
import AppCard from '../../common/AppCard.vue'
import BaseButton from '../../common/BaseButton.vue'
import BaseInput from '../../common/BaseInput.vue'
import AppNotice from '../../common/AppNotice.vue'
import PaginationControl from '../../common/PaginationControl.vue'
import LinkItem from './LinkItem.vue'
const props = defineProps({ links: Array, pagination: Object, query: String, sort: String, loading: Boolean, error: String, offline: Boolean })
const emit = defineEmits(['search', 'sort', 'page', 'retry'])
const search = ref(props.query)
watch(() => props.query, (value) => { search.value = value })
function clear() { search.value = ''; emit('search', '') }
</script>
<template>
  <section class="history" aria-labelledby="history-title">
    <div class="history-heading"><div><p class="eyebrow">SHARED WORKSPACE</p><h2 id="history-title">Link collection <span class="count">{{ pagination.totalElements }}</span></h2></div><p class="section-description">Find and reuse your saved links.</p></div>
    <AppCard class="collection" :aria-busy="loading">
      <div class="collection-toolbar">
        <form role="search" @submit.prevent="$emit('search', search)">
          <BaseInput id="search" v-model="search" label="Filter destination URLs" hide-label type="search" maxlength="4096" placeholder="Search destination URLs…" />
          <BaseButton type="submit" variant="secondary" :disabled="offline || loading"><Search :size="16" aria-hidden="true" />Search</BaseButton>
          <BaseButton v-if="query || search" variant="secondary" :disabled="offline || loading" @click="clear">Clear</BaseButton>
        </form>
        <div class="sort-control"><label for="link-sort" class="sr-only">Sort links</label><select id="link-sort" :value="sort" :disabled="offline || loading" @change="$emit('sort', $event.target.value)"><option value="createdAt,desc">Newest first</option><option value="createdAt,asc">Oldest first</option><option value="originalUrl,asc">Destination A–Z</option><option value="originalUrl,desc">Destination Z–A</option></select></div>
      </div>
      <p v-if="loading" class="list-status" role="status">Loading your links…</p>
      <AppNotice v-else-if="error" tone="error">{{ error }} <BaseButton variant="secondary" :disabled="offline" @click="$emit('retry')"><RotateCcw :size="16" aria-hidden="true" />Retry</BaseButton></AppNotice>
      <template v-else>
        <ul v-if="links.length" class="link-list"><LinkItem v-for="link in links" :key="link.code" :link="link" /></ul>
        <div v-else class="empty-state" role="status"><FolderOpen :size="32" aria-hidden="true" /><p>{{ offline ? 'Reconnect to load your links.' : query ? 'No matching links. Try another destination URL.' : 'Your collection starts here.' }}</p><span v-if="!offline && !query">Create a short link above and it will appear here.</span></div>
      </template>
      <PaginationControl :pagination="pagination" :disabled="offline || loading" @change="$emit('page', $event)" />
    </AppCard>
    <p class="collection-note">All links created on this instance are visible in this collection.</p>
  </section>
</template>
