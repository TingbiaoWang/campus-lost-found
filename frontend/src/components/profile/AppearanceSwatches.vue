<script setup>
import { Check } from '@element-plus/icons-vue'

defineProps({
  name: { type: String, required: true },
  options: { type: Array, required: true },
  mode: { type: String, default: 'theme' },
})

const selected = defineModel({ type: String, required: true })
</script>

<template>
  <div class="swatch-grid">
    <label
      v-for="option in options"
      :key="option.value"
      class="swatch"
      :class="{ selected: selected === option.value }"
    >
      <input v-model="selected" type="radio" :name="name" :value="option.value" />
      <span
        class="swatch-preview"
        :class="mode === 'sidebar' ? 'preview-sidebar' : 'preview-theme'"
        :data-palette="mode === 'theme' ? option.value : undefined"
        :data-sidebar="mode === 'sidebar' ? option.value : undefined"
        aria-hidden="true"
      >
        <span></span><span></span><span></span>
      </span>
      <span class="swatch-caption">
        <span>{{ option.label }}</span>
        <el-icon v-if="selected === option.value" aria-hidden="true"><Check /></el-icon>
      </span>
    </label>
  </div>
</template>

<style scoped>
.swatch-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
}
.swatch {
  position: relative;
  display: grid;
  min-width: 0;
  gap: 7px;
  padding: 7px;
  border: 1px solid var(--campus-border);
  border-radius: 10px;
  background: var(--campus-surface);
  cursor: pointer;
}
.swatch:hover,
.swatch.selected {
  border-color: var(--campus-accent);
}
.swatch.selected {
  background: var(--campus-tint);
}
.swatch input {
  position: absolute;
  width: 1px;
  height: 1px;
  opacity: 0;
}
.swatch:has(input:focus-visible) {
  outline: 2px solid var(--campus-accent);
  outline-offset: 2px;
}
.swatch-preview {
  display: grid;
  gap: 4px;
  align-content: start;
  min-height: 47px;
  padding: 9px 8px;
  border-radius: 6px;
  background: var(--campus-soft);
  overflow: hidden;
}
.preview-theme {
  background: linear-gradient(115deg, var(--campus-accent-start), var(--campus-accent-end));
}
.preview-sidebar {
  background: var(--sidebar-bg);
  border: 1px solid var(--sidebar-border);
  color: var(--sidebar-text);
}
.swatch-preview span {
  height: 4px;
  border-radius: 3px;
}
.preview-theme span {
  width: 45%;
  background: #ffffff94;
}
.preview-theme span:nth-child(2) {
  width: 27%;
  background: #ffffff63;
}
.preview-theme span:last-child {
  width: 20%;
  margin-top: 2px;
  background: #fff;
}
.preview-sidebar span {
  width: 45%;
  background: currentColor;
  opacity: 0.44;
}
.preview-sidebar span:nth-child(2) {
  height: 9px;
  width: 70%;
  background: var(--sidebar-selected-bg);
  opacity: 1;
}
.preview-sidebar span:last-child {
  width: 33%;
}
.swatch-caption {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 4px;
  padding: 0 2px;
  color: var(--campus-ink);
  font-size: 13px;
  line-height: 1.4;
}
.swatch-caption .el-icon {
  flex-shrink: 0;
  color: var(--campus-accent);
}
@container workspace (max-width: 770px) {
  .swatch-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@container workspace (max-width: 450px) {
  .swatch-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px;
  }
}
</style>
