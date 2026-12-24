<script setup>
import { Box } from '@element-plus/icons-vue'

defineProps({
  title: { type: String, required: true },
  description: { type: String, default: '' },
  icon: { type: Object, default: () => Box },
})
</script>

<template>
  <div class="panel-empty" role="status">
    <span class="empty-icon" aria-hidden="true"
      ><el-icon><component :is="icon" /></el-icon
    ></span>
    <div>
      <strong>{{ title }}</strong>
      <p v-if="description">{{ description }}</p>
      <slot />
    </div>
  </div>
</template>

<style scoped>
.panel-empty {
  display: flex;
  align-items: center;
  gap: 13px;
  width: 100%;
  padding: 14px;
  border: 1px solid var(--campus-border);
  border-radius: 11px;
  background: var(--campus-soft);
}
.empty-icon {
  display: grid;
  place-items: center;
  flex: 0 0 36px;
  height: 36px;
  border-radius: 10px;
  background: var(--campus-tint);
  color: var(--campus-accent);
  font-size: 19px;
}
.panel-empty strong {
  font-size: 14px;
}
.panel-empty p {
  margin: 3px 0;
  color: var(--campus-muted);
  line-height: 1.55;
  font-size: 13px;
}
</style>
