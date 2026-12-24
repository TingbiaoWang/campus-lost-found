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
  background: white;
  border: 1px solid #e5e9f2;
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
  border-color: #b8ace9;
  box-shadow: 0 6px 20px #6356ac12;
}
.report-cover {
  position: relative;
  aspect-ratio: 16/10;
  background: #f0f2f8;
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
  color: #9aa5b9;
  font-size: 12px;
}
.cover-empty .el-icon {
  font-size: 40px;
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
  color: #7d899f;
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
  background: #f0edf9;
  color: #7865b8;
  border-radius: 5px;
  padding: 4px 7px;
}
.report-time {
  font-size: 12px;
  color: #8e99aa;
}
</style>
