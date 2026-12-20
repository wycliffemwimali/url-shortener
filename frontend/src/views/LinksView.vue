<script setup>
import { inject } from 'vue'
import LinkForm from '../components/domain/links/LinkForm.vue'
import LinkCollection from '../components/domain/links/LinkCollection.vue'
import { useLinks } from '../composables/useLinks'
import { onlineKey } from '../composables/keys'
const online = inject(onlineKey)
const { links, pagination, query, sort, changeSort, fieldErrors, correlationId, loading, creating, error, createError, createdLink, load, create, search } = useLinks(online)
</script>
<template>
  <section class="intro"><p class="eyebrow">SIMPLER SHARING, EVERY DAY</p><h1>Long destination.<br><span>Shorter connection.</span></h1><p>Create a reliable short link, copy it, and share it.<br>Your destinations stay together in one workspace.</p></section>
  <LinkForm :busy="creating" :offline="!online" :error="createError" :field-errors="fieldErrors" :correlation-id="correlationId" :result="createdLink" @submit="create" />
  <LinkCollection :links="links" :pagination="pagination" :query="query" :sort="sort" :loading="loading" :error="error" :offline="!online" @search="search" @sort="changeSort" @page="load" @retry="load(pagination.page)" />
</template>
