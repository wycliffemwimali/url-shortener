<script setup>
import { inject } from 'vue'
import LinkForm from '../components/links/LinkForm.vue'
import LinkCollection from '../components/links/LinkCollection.vue'
import { useLinks } from '../composables/useLinks'
import { onlineKey } from '../composables/keys'
const online = inject(onlineKey)
const { links, pagination, query, loading, creating, error, createError, createdLink, load, create, search } = useLinks(online)
</script>
<template>
  <section class="intro"><p class="eyebrow">LESS LINK. MORE IMPACT.</p><h1>Good things.<br><span>Short links.</span></h1><p>Turn a long URL into a little link that’s easy to share.<br>Simple, tidy, and ready to go.</p></section>
  <LinkForm :busy="creating" :offline="!online" :error="createError" :result="createdLink" @submit="create" />
  <LinkCollection :links="links" :pagination="pagination" :query="query" :loading="loading" :error="error" :offline="!online" @search="search" @page="load" @retry="load(pagination.page)" />
</template>
