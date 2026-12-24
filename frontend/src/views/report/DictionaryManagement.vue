<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { dictionariesApi } from '../../api/dictionaries'
import { tableSize } from '../../stores/preferences'
import { locationOptions } from '../../config/reports'

const type = ref('CATEGORY')
const rows = ref([])
const loading = ref(false)
const dialog = ref(false)
const saving = ref(false)
const form = reactive({ id: null, name: '', parentId: null, enabled: true })
const entries = computed(() => locationOptions(rows.value))
const title = computed(() => (type.value === 'CATEGORY' ? '物品类别' : '校园地点'))
let sequence = 0
async function load() {
  const requestId = ++sequence
  loading.value = true
  try {
    const result = await dictionariesApi.adminList(type.value)
    if (requestId === sequence) rows.value = result
  } catch (error) {
    if (requestId === sequence) ElMessage.error(error.message)
  } finally {
    if (requestId === sequence) loading.value = false
  }
}
function changeTab() {
  rows.value = []
  load()
}
function edit(row) {
  Object.assign(
    form,
    row
      ? { id: row.id, name: row.name, parentId: row.parentId, enabled: row.enabled }
      : { id: null, name: '', parentId: null, enabled: true },
  )
  dialog.value = true
}
async function save() {
  if (!form.name.trim()) {
    ElMessage.warning('请输入名称')
    return
  }
  saving.value = true
  try {
    const body = {
      name: form.name.trim(),
      parentId: type.value === 'LOCATION' ? form.parentId || null : null,
      enabled: form.enabled,
    }
    if (form.id) await dictionariesApi.update(type.value, form.id, body)
    else await dictionariesApi.create(type.value, body)
    ElMessage.success('保存成功')
    dialog.value = false
    load()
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
        <h1>类别与地点字典</h1>
        <p>维护物品分类及校园地点，统一发布和检索的选项。</p>
      </div>
      <el-button type="primary" class="primary-gradient" :icon="Plus" @click="edit()"
        >添加{{ title }}</el-button
      >
    </div>
    <section class="surface data-surface">
      <el-tabs v-model="type" @tab-change="changeTab"
        ><el-tab-pane label="物品类别" name="CATEGORY" /><el-tab-pane
          label="校园地点"
          name="LOCATION"
      /></el-tabs>
      <el-table v-loading="loading" :data="entries" :size="tableSize" stripe row-key="id">
        <el-table-column prop="id" label="ID" width="90" />
        <el-table-column prop="name" label="名称" min-width="150" />
        <el-table-column v-if="type === 'LOCATION'" prop="label" label="完整地点" min-width="220" />
        <el-table-column label="状态" width="120"
          ><template #default="{ row }"
            ><el-tag :type="row.enabled ? 'success' : 'info'">{{
              row.enabled ? '启用' : '停用'
            }}</el-tag></template
          ></el-table-column
        >
        <el-table-column label="操作" width="100"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="edit(row)">编辑</el-button></template
          ></el-table-column
        >
      </el-table>
    </section>
    <el-dialog
      v-model="dialog"
      :title="(form.id ? '编辑' : '添加') + title"
      width="480px"
      destroy-on-close
    >
      <el-form label-position="top">
        <el-form-item label="名称" required
          ><el-input v-model="form.name" maxlength="80"
        /></el-form-item>
        <el-form-item v-if="type === 'LOCATION'" label="上级地点"
          ><el-select v-model="form.parentId" clearable filterable placeholder="顶级地点"
            ><el-option
              v-for="item in entries.filter((item) => item.id !== form.id)"
              :key="item.id"
              :label="item.label"
              :value="item.id" /></el-select
        ></el-form-item>
        <el-form-item label="状态"
          ><el-switch v-model="form.enabled" active-text="启用" inactive-text="停用"
        /></el-form-item>
      </el-form>
      <template #footer
        ><el-button @click="dialog = false">取消</el-button
        ><el-button type="primary" :loading="saving" @click="save">保存</el-button></template
      >
    </el-dialog>
  </div>
</template>
