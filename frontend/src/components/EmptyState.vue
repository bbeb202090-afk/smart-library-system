<template>
  <div class="empty">
    <span class="empty-icon">
      <AppIcon :name="icon" :size="26" />
    </span>
    <strong>{{ title }}</strong>
    <p v-if="description">{{ description }}</p>
    <slot />
  </div>
</template>

<script setup>
import AppIcon from './AppIcon.vue'

defineProps({
  icon: { type: String, default: 'book' },
  title: { type: String, default: '暂无内容' },
  description: { type: String, default: '' }
})
</script>

<style scoped>
.empty strong {
  font-family: var(--font-serif);
  font-size: 16px;
  color: var(--pine);
  font-weight: 600;
}

.empty p {
  max-width: 360px;
  font-size: 13px;
  line-height: 1.7;
}
</style>
