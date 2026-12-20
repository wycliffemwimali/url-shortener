<script setup>
import { computed } from 'vue'
defineOptions({ inheritAttrs: false })
const props = defineProps({ id: { type: String, required: true }, label: { type: String, required: true }, hideLabel: Boolean, hint: String, error: String })
const model = defineModel({ default: '' })
const describedBy = computed(() => [props.hint && `${props.id}-hint`, props.error && `${props.id}-error`].filter(Boolean).join(' ') || undefined)
</script>
<template>
  <div class="field">
    <label :for="id" :class="{ 'sr-only': hideLabel }">{{ label }}</label>
    <input :id="id" v-model="model" v-bind="$attrs" :aria-describedby="describedBy" :aria-invalid="error ? true : undefined">
    <p v-if="hint" :id="`${id}-hint`" class="hint">{{ hint }}</p>
    <p v-if="error" :id="`${id}-error`" class="field-error">{{ error }}</p>
  </div>
</template>
