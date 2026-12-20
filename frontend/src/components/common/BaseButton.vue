<script setup>
defineProps({ variant: { type: String, default: 'primary' }, busy: Boolean, disabled: Boolean })
</script>
<template><button type="button" :class="['button', `button--${variant}`]" :disabled="disabled || busy" :aria-busy="busy || undefined"><slot /></button></template>
