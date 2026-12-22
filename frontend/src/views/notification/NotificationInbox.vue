<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { notificationsApi } from '../../api/notifications'
import { setUnreadCount, unreadCount } from '../../stores/notifications'
import { dateText } from '../../config/reports'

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
  <div>
    <div class="page-heading">
      <div>
        <h1>站内消息</h1>
        <p>接收发布审核、匹配推荐和认领交接的通知。</p>
      </div>
      <el-button :loading="saving" :disabled="unreadCount === 0" @click="readAll"
        >全部标为已读</el-button
      >
    </div>
    <section class="surface" v-loading="loading">
      <el-switch v-model="unreadOnly" active-text="只看未读" @change="search" />
      <ul v-if="rows.length" class="inbox">
        <li v-for="row in rows" :key="row.id">
          <div class="message-title">
            <el-tag size="small" effect="light">{{ types[row.type] || '通知' }}</el-tag
            ><strong>{{ row.title }}</strong
            ><el-tag v-if="!row.readAt" type="danger" size="small" effect="plain">未读</el-tag
            ><time>{{ dateText(row.createdAt) }}</time>
          </div>
          <p>{{ row.content }}</p>
          <el-button link type="primary" :disabled="saving" @click="read(row, true)"
            >查看相关记录</el-button
          >
          <el-button v-if="!row.readAt" link :disabled="saving" @click="read(row)"
            >标为已读</el-button
          >
        </li>
      </ul>
      <el-empty v-else description="暂无消息" />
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
.inbox {
  margin: 12px 0 0;
  padding: 0;
  list-style: none;
}
.inbox li {
  border-top: 1px solid #ebedf4;
  padding: 14px 0;
}
.message-title {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.message-title time {
  margin-left: auto;
  font-size: 12px;
  color: #768399;
}
.inbox p {
  margin: 8px 0;
  color: #536078;
  overflow-wrap: anywhere;
}
</style>
