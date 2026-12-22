<script setup>
import { onMounted, ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { matchingApi } from '../../api/matching'

const rows = ref([])
const loading = ref(false)
const dialog = ref(false)
const saving = ref(false)
const selected = ref(null)
const form = ref(null)
const columns = [
  ['categoryWeight', '类别'],
  ['locationWeight', '地点'],
  ['timeWeight', '时间'],
  ['colorWeight', '颜色'],
  ['textWeight', '名称与描述'],
]
const weightTotal = computed(() =>
  columns.reduce((sum, [key]) => sum + (form.value?.[key] || 0), 0),
)

async function load() {
  loading.value = true
  try {
    rows.value = await matchingApi.rules()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    loading.value = false
  }
}
function edit(row) {
  selected.value = row
  form.value = { ...row.rule }
  dialog.value = true
}
async function save() {
  if (weightTotal.value !== 100) {
    ElMessage.warning('各项权重之和必须为100')
    return
  }
  if (!form.value.thresholdScore) {
    ElMessage.warning('请填写推荐阈值')
    return
  }
  saving.value = true
  try {
    await matchingApi.saveRule(selected.value.categoryId, form.value)
    ElMessage.success('匹配策略已保存，下一次刷新时生效')
    dialog.value = false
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
        <h1>匹配策略</h1>
        <p>按物品类别设置各特征权重与推荐阈值。</p>
      </div>
    </div>
    <section class="surface">
      <el-table v-loading="loading" :data="rows" stripe row-key="categoryId">
        <el-table-column prop="categoryName" label="物品类别" min-width="130" />
        <el-table-column
          v-for="[key, label] in columns"
          :key="key"
          :prop="'rule.' + key"
          :label="label"
          min-width="105"
        />
        <el-table-column prop="rule.thresholdScore" label="推荐阈值" min-width="95" />
        <el-table-column label="版本" width="85"
          ><template #default="{ row }">{{ row.rule.version || '默认' }}</template></el-table-column
        >
        <el-table-column label="操作" width="90" fixed="right"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="edit(row)">编辑</el-button></template
          ></el-table-column
        >
      </el-table>
    </section>
    <el-dialog
      v-model="dialog"
      :title="'匹配策略 · ' + (selected?.categoryName || '')"
      width="500px"
      destroy-on-close
    >
      <el-form v-if="form" label-width="110px">
        <el-form-item v-for="[key, label] in columns" :key="key" :label="label"
          ><el-input-number v-model="form[key]" :min="0" :max="100" :precision="0"
        /></el-form-item>
        <el-form-item label="权重合计"
          ><el-tag :type="weightTotal === 100 ? 'success' : 'warning'"
            >{{ weightTotal }} / 100</el-tag
          ></el-form-item
        >
        <el-form-item label="推荐阈值"
          ><el-input-number v-model="form.thresholdScore" :min="1" :max="100" :precision="0"
        /></el-form-item>
      </el-form>
      <template #footer
        ><el-button @click="dialog = false">取消</el-button
        ><el-button type="primary" :loading="saving" @click="save">保存</el-button></template
      >
    </el-dialog>
  </div>
</template>
