<script setup>
import { reportTimeText, reportTypes } from '../../config/reports'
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
        <dl class="detail-facts">
          <div>
            <dt>物品类别</dt>
            <dd>{{ report.categoryName }}</dd>
          </div>
          <div>
            <dt>发生地点</dt>
            <dd>{{ report.locationName }}</dd>
          </div>
          <div>
            <dt>发生时间</dt>
            <dd>{{ reportTimeText(report) }}</dd>
          </div>
          <div>
            <dt>发布者</dt>
            <dd>{{ report.ownerName }}</dd>
          </div>
          <div>
            <dt>颜色</dt>
            <dd>{{ report.color || '—' }}</dd>
          </div>
          <div>
            <dt>品牌型号</dt>
            <dd>{{ report.brand || '—' }}</dd>
          </div>
        </dl>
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
  background: var(--campus-soft);
}
.detail-facts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
  margin: 0;
}
.detail-facts div {
  padding: 9px 11px;
  border-radius: 8px;
  background: var(--campus-soft);
}
.detail-facts dt {
  color: var(--campus-muted);
  font-size: 12px;
}
.detail-facts dd {
  margin: 4px 0 0;
  color: var(--campus-ink);
  font-size: 14px;
  line-height: 1.5;
  overflow-wrap: anywhere;
}
h3 {
  margin: 20px 0 8px;
  font-size: 15px;
}
.description {
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  line-height: 1.8;
  color: var(--campus-muted);
  margin-bottom: 14px;
}
</style>
