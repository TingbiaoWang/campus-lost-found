<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { notificationsApi } from '../../api/notifications'
import { setUnreadCount, unreadCount } from '../../stores/notifications'
import { dateText } from '../../config/reports'
import { Bell } from '@element-plus/icons-vue'
import PanelEmpty from '../../components/common/PanelEmpty.vue'

const router = useRouter()
const rows = ref([])
const page = ref(1)
const size = 10
const total = ref(0)
const unreadOnly = ref(false)
const loading = ref(false)
const saving = ref(false)
const types = { CLAIM: '认领', MATCH: '匹配', REVIEW: '审核' }
let sequence = 0

async function load() {
  const request = ++sequence
  loading.value = true
  try {
    const result = await notificationsApi.list({
      page: page.value,
      size,
      unreadOnly: unreadOnly.value,
    })
    if (request === sequence) {
      rows.value = result.items
      total.value = result.total
      setUnreadCount(result.unreadCount)
    }
  } catch (error) {
    if (request === sequence) ElMessage.error(error.message)
  } finally {
    if (request === sequence) loading.value = false
  }
}
function search() {
  page.value = 1
  load()
}
async function read(row, go = false) {
  if (saving.value) return
  saving.value = true
  try {
    if (!row.readAt) await notificationsApi.read(row.id)
    if (go) await router.push(row.targetPath)
    else if (unreadOnly.value && rows.value.length === 1 && page.value > 1) {
      page.value -= 1
      await load()
    } else await load()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    saving.value = false
  }
}
async function readAll() {
  saving.value = true
  try {
    await notificationsApi.readAll()
    page.value = 1
    await load()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    saving.value = false
  }
}
onMounted(load)
</script>

<template>
  <div class="reading-page">
    <div class="page-heading">
      <div>
        <h1>站内消息</h1>
        <p>接收发布审核、匹配推荐和认领交接的通知。</p>
      </div>
      <el-button :loading="saving" :disabled="unreadCount === 0" @click="readAll"
        >全部标为已读</el-button
      >
    </div>
    <section class="surface inbox-panel" v-loading="loading">
      <div class="inbox-toolbar">
        <div>
          <strong>消息列表</strong><span>{{ unreadCount }} 条未读</span>
        </div>
        <el-switch v-model="unreadOnly" active-text="只看未读" @change="search" />
      </div>
      <ul v-if="rows.length" class="inbox">
        <li v-for="row in rows" :key="row.id" :class="{ unread: !row.readAt }">
          <div class="message-copy">
            <div class="message-title">
              <el-tag size="small" effect="light">{{ types[row.type] || '通知' }}</el-tag>
              <strong>{{ row.title }}</strong>
              <el-tag v-if="!row.readAt" type="danger" size="small" effect="plain">未读</el-tag>
            </div>
            <p>{{ row.content }}</p>
          </div>
          <div class="message-actions">
            <time>{{ dateText(row.createdAt) }}</time>
            <div>
              <el-button link type="primary" :disabled="saving" @click="read(row, true)"
                >查看相关记录</el-button
              >
              <el-button v-if="!row.readAt" link :disabled="saving" @click="read(row)"
                >标为已读</el-button
              >
            </div>
          </div>
        </li>
      </ul>
      <PanelEmpty
        v-else-if="!loading"
        :icon="Bell"
        :title="unreadOnly ? '没有未读消息' : '暂无站内消息'"
        :description="
          unreadOnly
            ? '关闭「只看未读」可以查看已读消息。'
            : '新的审核、匹配和认领消息会在这里显示。'
        "
      />
      <div v-if="total > size" class="pagination-bar">
        <el-pagination
          v-model:current-page="page"
          :page-size="size"
          :total="total"
          layout="total,prev,pager,next"
          @current-change="load"
        />
      </div>
    </section>
  </div>
</template>

<style scoped>
.inbox-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 12px;
  margin-bottom: 14px;
}
.inbox-toolbar > div {
  display: flex;
  align-items: center;
  gap: 9px;
}
.inbox-toolbar span {
  color: var(--campus-muted);
  font-size: 13px;
}
.inbox {
  display: grid;
  gap: 8px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.inbox li {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 8px 18px;
  padding: 13px 14px;
  border: 1px solid var(--campus-border);
  border-inline-start: 3px solid var(--campus-border);
  border-radius: 9px;
  background: var(--campus-soft);
}
.inbox li.unread {
  border-inline-start-color: var(--campus-accent);
  background: var(--campus-surface);
}
.message-title {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.message-actions {
  text-align: right;
}
.message-actions time {
  display: block;
  margin-bottom: 4px;
  font-size: 12px;
  color: var(--campus-muted);
}
.inbox p {
  margin-top: 6px;
  color: var(--campus-muted);
  font-size: 13px;
  line-height: 1.6;
  overflow-wrap: anywhere;
}
@container workspace (max-width: 570px) {
  .inbox li {
    grid-template-columns: 1fr;
  }
  .message-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: space-between;
    gap: 5px 10px;
    text-align: left;
  }
}
</style>
