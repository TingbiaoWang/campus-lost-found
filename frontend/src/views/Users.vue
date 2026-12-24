<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Search, Refresh } from '@element-plus/icons-vue'
import { usersApi } from '../api/users'
import { session } from '../stores/session'
import { tableSize } from '../stores/preferences'
import { USERNAME_MAX_LENGTH, validateUsername } from '../utils/username'

const query = ref('')
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const dialog = ref(false)
const saving = ref(false)
const form = reactive({
  id: null,
  username: '',
  displayName: '',
  email: '',
  role: 'USER',
  enabled: true,
  password: '',
})
let sequence = 0
async function load() {
  const id = ++sequence
  loading.value = true
  try {
    const params = new URLSearchParams({ query: query.value, page: page.value, size: size.value })
    const result = await usersApi.list(params)
    if (id === sequence) {
      rows.value = result.items
      total.value = result.total
    }
  } catch (e) {
    if (id === sequence) ElMessage.error(e.message)
  } finally {
    if (id === sequence) loading.value = false
  }
}
function search() {
  page.value = 1
  load()
}
function reset() {
  query.value = ''
  search()
}
function edit(row) {
  Object.assign(
    form,
    row
      ? { ...row, password: '' }
      : {
          id: null,
          username: '',
          displayName: '',
          email: '',
          role: 'USER',
          enabled: true,
          password: '',
        },
  )
  dialog.value = true
}
async function save() {
  if (!form.username.trim() || !form.displayName.trim() || (!form.id && !form.password)) {
    ElMessage.warning('请填写必填项')
    return
  }
  const usernameError = validateUsername(form.username)
  if (usernameError) {
    ElMessage.warning(usernameError)
    return
  }
  saving.value = true
  try {
    const body = {
      username: form.username.trim(),
      displayName: form.displayName,
      email: form.email,
      role: form.role,
      enabled: form.enabled,
      password: form.password,
    }
    const updated = await (form.id ? usersApi.update(form.id, body) : usersApi.create(body))
    if (updated.id === session.user?.id) session.user = updated
    ElMessage.success(form.id ? '用户信息已更新' : '用户已添加')
    dialog.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}
function displayDate(value) {
  return value?.replace('T', ' ').slice(0, 19) || '—'
}
onMounted(load)
</script>

<template>
  <div>
    <div class="page-heading">
      <div>
        <h1>用户管理</h1>
        <p>管理校园平台账号、角色权限与账户状态。</p>
      </div>
      <el-button type="primary" :icon="Plus" class="primary-gradient" @click="edit()"
        >添加用户</el-button
      >
    </div>
    <section class="surface data-surface">
      <div class="table-toolbar">
        <div class="search-tools">
          <el-input
            v-model="query"
            placeholder="搜索用户名、姓名或邮箱"
            :prefix-icon="Search"
            clearable
            @keyup.enter="search"
            @clear="search"
          /><el-button type="primary" @click="search">搜索</el-button
          ><el-button :icon="Refresh" @click="reset">重置</el-button>
        </div>
        <span class="muted">共 {{ total }} 名用户</span>
      </div>
      <el-table
        v-loading="loading"
        :data="rows"
        :size="tableSize"
        stripe
        row-key="id"
        class="user-table"
      >
        <el-table-column prop="id" label="ID" width="75" align="center" />
        <el-table-column label="用户" min-width="175"
          ><template #default="{ row }"
            ><div class="table-user">
              <div class="small-avatar">{{ row.displayName?.slice(0, 1) }}</div>
              <div>
                <strong>{{ row.displayName }}</strong
                ><span>{{ row.username }}</span>
              </div>
            </div></template
          ></el-table-column
        >
        <el-table-column prop="email" label="邮箱" min-width="170"
          ><template #default="{ row }">{{ row.email || '—' }}</template></el-table-column
        >
        <el-table-column label="权限" width="115"
          ><template #default="{ row }"
            ><el-tag :type="row.role === 'ADMIN' ? 'primary' : 'info'" effect="light">{{
              row.role === 'ADMIN' ? '管理员' : '普通用户'
            }}</el-tag></template
          ></el-table-column
        >
        <el-table-column label="状态" width="105"
          ><template #default="{ row }"
            ><el-tag :type="row.enabled ? 'success' : 'danger'" effect="light">{{
              row.enabled ? '正常' : '已停用'
            }}</el-tag></template
          ></el-table-column
        >
        <el-table-column label="创建时间" min-width="175"
          ><template #default="{ row }">{{ displayDate(row.createdAt) }}</template></el-table-column
        >
        <el-table-column label="操作" width="100" fixed="right"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="edit(row)">编辑</el-button></template
          ></el-table-column
        >
      </el-table>
      <div class="pagination-bar">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="search"
        />
      </div>
    </section>
    <el-dialog
      v-model="dialog"
      :title="form.id ? '编辑用户' : '添加用户'"
      width="500px"
      destroy-on-close
    >
      <el-form label-width="96px">
        <el-form-item label="用户名" required
          ><el-input
            v-model="form.username"
            placeholder="至少2个字符，须包含文字或字母"
            :maxlength="USERNAME_MAX_LENGTH"
        /></el-form-item>
        <el-form-item label="姓名或昵称" required
          ><el-input v-model="form.displayName"
        /></el-form-item>
        <el-form-item label="邮箱"
          ><el-input v-model="form.email" placeholder="选填"
        /></el-form-item>
        <el-form-item label="角色" required
          ><el-select v-model="form.role" :disabled="form.id === session.user?.id"
            ><el-option label="普通用户" value="USER" /><el-option
              label="管理员"
              value="ADMIN" /></el-select
        ></el-form-item>
        <el-form-item label="账户状态"
          ><el-switch
            v-model="form.enabled"
            :disabled="form.id === session.user?.id"
            active-text="启用"
            inactive-text="停用"
        /></el-form-item>
        <el-form-item label="密码" :required="!form.id"
          ><el-input
            v-model="form.password"
            type="password"
            show-password
            :placeholder="form.id ? '留空则保持原密码' : '至少8个字符'"
        /></el-form-item>
      </el-form>
      <template #footer
        ><el-button @click="dialog = false">取消</el-button
        ><el-button type="primary" :loading="saving" @click="save">保存</el-button></template
      >
    </el-dialog>
  </div>
</template>
