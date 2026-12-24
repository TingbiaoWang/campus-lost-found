<script setup>
import { Box } from '@element-plus/icons-vue'
import { photoUrl } from '../../api/reports'
import { reportTimeText, reportTypes } from '../../config/reports'

defineProps({ report: { type: Object, required: true } })
defineEmits(['open'])
</script>

<template>
  <button class="report-card" type="button" @click="$emit('open', report.id)">
    <div class="report-cover">
      <img
        v-if="report.photoIds.length"
        :src="photoUrl(report.photoIds[0])"
        :alt="report.title"
        loading="lazy"
      />
      <div v-else class="cover-empty">
        <el-icon><Box /></el-icon><span>暂无图片</span>
      </div>
      <el-tag
        class="type-label"
        :type="report.type === 'LOST' ? 'warning' : 'success'"
        effect="light"
        >{{ reportTypes[report.type] }}</el-tag
      >
    </div>
    <div class="report-card-body">
      <h3>{{ report.title }}</h3>
      <p class="report-desc">{{ report.description }}</p>
      <div class="report-meta">
        <span>{{ report.categoryName }}</span
        ><span>{{ report.locationName }}</span>
      </div>
      <p class="report-time">{{ reportTimeText(report) }}</p>
    </div>
  </button>
</template>

<style scoped>
.report-card {
  background: var(--campus-surface);
  border: 1px solid var(--campus-border);
  border-radius: 12px;
  padding: 0;
  overflow: hidden;
  text-align: left;
  color: var(--el-text-color-primary);
  min-width: 0;
  transition:
    border-color 0.15s,
    box-shadow 0.15s;
}
.report-card:hover {
  border-color: var(--el-color-primary-light-5);
  box-shadow: 0 6px 20px #25304612;
}
.report-cover {
  position: relative;
  aspect-ratio: 2 / 1;
  background: var(--campus-soft);
}
.report-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.cover-empty {
  display: grid;
  justify-items: center;
  align-content: center;
  height: 100%;
  gap: 8px;
  color: var(--campus-muted);
  font-size: 12px;
}
.cover-empty .el-icon {
  padding: 8px;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: var(--campus-tint);
  color: var(--campus-accent);
  font-size: 24px;
}
.type-label {
  position: absolute;
  top: 12px;
  left: 12px;
}
.report-card-body {
  padding: 16px;
}
.report-card-body h3 {
  margin: 0 0 8px;
  font-size: 16px;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.report-desc {
  font-size: 13px;
  color: var(--campus-muted);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.report-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 13px 0;
  font-size: 12px;
}
.report-meta span {
  background: var(--el-color-primary-light-9);
  color: var(--campus-accent);
  border-radius: 5px;
  padding: 4px 7px;
}
.report-time {
  font-size: 12px;
  color: var(--campus-muted);
}
</style>
