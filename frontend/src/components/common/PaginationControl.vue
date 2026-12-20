<script setup>
import BaseButton from './BaseButton.vue'
defineProps({ pagination: { type: Object, required: true }, disabled: Boolean })
defineEmits(['change'])
</script>
<template>
  <nav v-if="pagination.totalPages > 1" class="pagination" aria-label="Link pages">
    <span>Page {{ pagination.page + 1 }} of {{ pagination.totalPages }}</span>
    <div><BaseButton variant="secondary" :disabled="disabled || pagination.page === 0" @click="$emit('change', pagination.page - 1)">← Previous</BaseButton><BaseButton variant="secondary" :disabled="disabled || !pagination.hasNext" @click="$emit('change', pagination.page + 1)">Next →</BaseButton></div>
  </nav>
</template>
