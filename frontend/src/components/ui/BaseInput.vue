<script setup>
defineOptions({ inheritAttrs: false })
defineProps({ id: { type: String, required: true }, label: { type: String, required: true }, hideLabel: Boolean, hint: String })
const model = defineModel({ default: '' })
</script>
<template>
  <div class="field">
    <label :for="id" :class="{ 'sr-only': hideLabel }">{{ label }}</label>
    <input :id="id" v-model="model" v-bind="$attrs" :aria-describedby="hint ? `${id}-hint` : undefined">
    <p v-if="hint" :id="`${id}-hint`" class="hint">{{ hint }}</p>
  </div>
</template>
