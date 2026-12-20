<script setup>
defineProps({ tone: { type: String, default: 'info' } })
</script>
<template><div :class="['notice', `notice--${tone}`]" :role="tone === 'error' ? 'alert' : 'status'"><slot /></div></template>
