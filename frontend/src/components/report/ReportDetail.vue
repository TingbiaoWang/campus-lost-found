<script setup>
import { dateText, reportTypes } from '../../config/reports'
import { photoUrl } from '../../api/reports'
import ReportStatusTag from './ReportStatusTag.vue'

defineProps({ report: { type: Object, default: null }, loading: { type: Boolean, default: false } })
const open = defineModel({ type: Boolean, default: false })
</script>

<template>
  <el-dialog v-model="open" title="物品详情" width="680px" destroy-on-close>
    <div v-loading="loading" class="detail-content">
      <template v-if="report">
        <div class="detail-heading">
          <div>
            <el-tag :type="report.type === 'LOST' ? 'warning' : 'success'">{{
              reportTypes[report.type]
            }}</el-tag>
            <h2>{{ report.title }}</h2>
          </div>
          <ReportStatusTag :status="report.status" />
        </div>
        <div v-if="report.photoIds.length" class="photo-gallery">
          <el-image
            v-for="(id, index) in report.photoIds"
            :key="id"
            :src="photoUrl(id)"
            :preview-src-list="report.photoIds.map(photoUrl)"
            :initial-index="index"
            fit="cover"
            preview-teleported
          />
        </div>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="物品类别">{{ report.categoryName }}</el-descriptions-item>
          <el-descriptions-item label="发生地点">{{ report.locationName }}</el-descriptions-item>
          <el-descriptions-item label="发生时间">{{
            dateText(report.occurredAt)
          }}</el-descriptions-item>
          <el-descriptions-item label="发布者">{{ report.ownerName }}</el-descriptions-item>
          <el-descriptions-item label="颜色">{{ report.color || '—' }}</el-descriptions-item>
          <el-descriptions-item label="品牌型号">{{ report.brand || '—' }}</el-descriptions-item>
        </el-descriptions>
        <h3>物品描述</h3>
        <p class="description">{{ report.description }}</p>
        <template v-if="report.privateFeature"
          ><h3>私密核验特征</h3>
          <p class="description">{{ report.privateFeature }}</p></template
        >
        <el-alert
          v-if="report.reviewReason && report.status === 'REJECTED'"
          type="error"
          :title="'驳回原因：' + report.reviewReason"
          :closable="false"
        />
      </template>
      <el-empty v-else-if="!loading" description="暂无详情" />
    </div>
    <template #footer
      ><el-button @click="open = false">关闭</el-button><slot name="actions" :report="report"
    /></template>
  </el-dialog>
</template>

<style scoped>
.detail-content {
  min-height: 120px;
}
.detail-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}
.detail-heading h2 {
  font-size: 22px;
  margin-top: 6px;
  overflow-wrap: anywhere;
}
.photo-gallery {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 20px;
}
.photo-gallery .el-image {
  width: 114px;
  height: 114px;
  border-radius: 8px;
  background: #f0f2f8;
}
h3 {
  margin: 20px 0 8px;
  font-size: 15px;
}
.description {
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  line-height: 1.8;
  color: #4f5e76;
  margin-bottom: 14px;
}
</style>
