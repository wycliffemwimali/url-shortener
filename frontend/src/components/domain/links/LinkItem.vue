<script setup>
import { ExternalLink } from '@lucide/vue'
import CopyLinkButton from '../../common/CopyLinkButton.vue'
defineProps({ link: { type: Object, required: true } })
const dateFormat = new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric' })
</script>
<template><li class="link-row"><span class="link-symbol"><ExternalLink :size="18" aria-hidden="true" /></span><div class="link-details"><a class="short-link" :href="link.shortUrl" target="_blank" rel="noopener noreferrer">{{ link.shortUrl.replace(/^https?:\/\//, '') }}</a><span class="destination" :title="link.originalUrl">{{ link.originalUrl }}</span></div><time class="date" :datetime="link.createdAt">{{ dateFormat.format(new Date(link.createdAt)) }}</time><CopyLinkButton :url="link.shortUrl" /></li></template>
