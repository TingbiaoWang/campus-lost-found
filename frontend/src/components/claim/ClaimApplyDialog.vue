<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { claimsApi } from '../../api/claims'
import { reportsApi } from '../../api/reports'

const open = defineModel({ type: Boolean, default: false })
const props = defineProps({
  found: { type: Object, required: true },
  lostId: { type: Number, default: null },
})
const emit = defineEmits(['applied'])
const proof = ref('')
const lostReportId = ref(null)
const options = ref([])
const loading = ref(false)
const saving = ref(false)
let sequence = 0

watch(
  open,
  async (visible) => {
    const request = ++sequence
    if (!visible) return
    proof.value = ''
    lostReportId.value = props.lostId
    options.value = []
    loading.value = true
    try {
      const result = await reportsApi.mine({
        type: 'LOST',
        status: 'PUBLISHED',
        page: 1,
        size: 100,
      })
      if (request === sequence) options.value = result.items
    } catch (error) {
      if (request === sequence) ElMessage.error(error.message)
    } finally {
      if (request === sequence) loading.value = false
    }
  },
  { immediate: true },
)

async function submit() {
  if (saving.value) return
  if (!proof.value.trim()) {
    ElMessage.warning('请填写认领证明')
    return
  }
  saving.value = true
  try {
    const result = await claimsApi.create({
      foundReportId: props.found.id,
      lostReportId: lostReportId.value || null,
      proof: proof.value.trim(),
    })
    ElMessage.success('认领申请已提交')
    open.value = false
    emit('applied', result)
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <el-dialog v-model="open" title="申请认领" width="530px" :close-on-click-modal="!saving">
    <el-form label-position="top" @submit.prevent="submit">
      <el-form-item label="物品"
        ><strong>{{ found.title }}</strong></el-form-item
      >
      <el-form-item label="关联我的寻物信息">
        <el-select
          v-model="lostReportId"
          clearable
          filterable
          :loading="loading"
          placeholder="选填"
        >
          <el-option v-for="item in options" :key="item.id" :label="item.title" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="认领证明" required>
        <el-input
          v-model="proof"
          type="textarea"
          :rows="5"
          maxlength="2000"
          show-word-limit
          placeholder="请描述只有你知道的物品特征或提供其他归属线索。证明仅供认领处理查看。"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button :disabled="saving" @click="open = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">提交申请</el-button>
    </template>
  </el-dialog>
</template>
