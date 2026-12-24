<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Close } from '@element-plus/icons-vue'
import { dictionariesApi } from '../../api/dictionaries'
import { reportsApi, photoUrl } from '../../api/reports'
import { locationOptions } from '../../config/reports'

const route = useRoute()
const router = useRouter()
const editId = computed(() => (route.query.id ? Number(route.query.id) : null))
const categories = ref([])
const locations = ref([])
const loading = ref(true)
const saving = ref(false)
const retained = ref([])
const uploads = ref([])
const useEstimatedTime = ref(false)
const form = reactive({
  type: route.query.type === 'FOUND' ? 'FOUND' : 'LOST',
  title: '',
  categoryId: null,
  locationId: null,
  occurredAt: '',
  occurredAtStart: '',
  color: '',
  brand: '',
  description: '',
  privateFeature: '',
})
const maxNewPhotos = computed(() => 5 - retained.value.length)
const isTimeRange = computed(() => form.type === 'LOST' && useEstimatedTime.value)
const disableFutureDate = (date) => date.getTime() > Date.now()

function fileChanged(file, list) {
  if (!['image/jpeg', 'image/png'].includes(file.raw?.type) || file.raw.size > 10 * 1024 * 1024) {
    uploads.value = list.filter((item) => item.uid !== file.uid)
    ElMessage.warning('请选择10MB以内的 JPEG 或 PNG 图片')
    return
  }
  uploads.value = list
}
function exceed() {
  ElMessage.warning('最多上传5张图片')
}
onMounted(async () => {
  try {
    const [categoryResult, locationResult] = await Promise.all([
      dictionariesApi.list('CATEGORY'),
      dictionariesApi.list('LOCATION'),
    ])
    categories.value = categoryResult
    locations.value = locationOptions(locationResult)
    if (editId.value) {
      const data = await reportsApi.detail(editId.value)
      Object.keys(form).forEach((key) => {
        form[key] = data[key] ?? ''
      })
      useEstimatedTime.value = Boolean(data.occurredAtStart)
      retained.value = [...data.photoIds]
      if (!categories.value.some((item) => item.id === form.categoryId)) form.categoryId = null
      if (!locations.value.some((item) => item.id === form.locationId)) form.locationId = null
    }
  } catch (error) {
    ElMessage.error(error.message)
    router.replace('/my-reports')
  } finally {
    loading.value = false
  }
})
async function submit() {
  if (saving.value) return
  if (
    !form.title.trim() ||
    !form.categoryId ||
    !form.locationId ||
    !form.occurredAt ||
    !form.description.trim()
  ) {
    ElMessage.warning('请填写物品名称、类别、地点、时间及描述')
    return
  }
  if (isTimeRange.value) {
    if (!form.occurredAtStart || form.occurredAtStart >= form.occurredAt) {
      ElMessage.warning('请填写遗失时间区间，最早时间必须早于最晚时间')
      return
    }
    const start = Date.parse(form.occurredAtStart + 'Z')
    const end = Date.parse(form.occurredAt + 'Z')
    if (end - start > 7 * 24 * 60 * 60 * 1000) {
      ElMessage.warning('遗失时间区间最长为7天')
      return
    }
  }
  saving.value = true
  try {
    const body = {
      ...form,
      occurredAtStart: isTimeRange.value ? form.occurredAtStart : null,
      retainedPhotoIds: retained.value,
    }
    const files = uploads.value.map((item) => item.raw).filter(Boolean)
    if (editId.value) await reportsApi.update(editId.value, body, files)
    else await reportsApi.create(body, files)
    ElMessage.success('信息已提交，等待管理员审核')
    router.push('/my-reports')
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div>
    <div class="page-heading">
      <div>
        <h1>{{ editId ? '修改发布信息' : '发布信息' }}</h1>
        <p>填写物品信息，提交审核后将在列表中公开。</p>
      </div>
      <el-button @click="router.push('/my-reports')">我的发布</el-button>
    </div>
    <div v-loading="loading">
      <el-form class="publish-layout" label-position="top" @submit.prevent="submit">
        <section class="surface publish-surface">
          <header class="publish-heading">
            <span class="step-number" aria-hidden="true">01</span>
            <div>
              <h2>基本信息</h2>
              <p>帮助他人判断物品、地点和时间是否相符。</p>
            </div>
          </header>
          <el-form-item label="信息类型" required
            ><el-radio-group v-model="form.type"
              ><el-radio-button label="寻物" value="LOST" /><el-radio-button
                label="拾物"
                value="FOUND" /></el-radio-group
          ></el-form-item>
          <div class="form-grid">
            <el-form-item label="物品名称" required
              ><el-input
                v-model="form.title"
                maxlength="100"
                show-word-limit
                placeholder="例如黑色无线耳机"
            /></el-form-item>
            <el-form-item label="物品类别" required
              ><el-select v-model="form.categoryId" placeholder="请选择"
                ><el-option
                  v-for="item in categories"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id" /></el-select
            ></el-form-item>
            <el-form-item label="颜色"
              ><el-input v-model="form.color" maxlength="50" placeholder="选填"
            /></el-form-item>
            <el-form-item label="品牌型号"
              ><el-input v-model="form.brand" maxlength="100" placeholder="选填"
            /></el-form-item>
            <el-form-item label="发生地点" class="form-span" required
              ><el-select v-model="form.locationId" filterable placeholder="请选择校园地点"
                ><el-option
                  v-for="item in locations"
                  :key="item.id"
                  :label="item.label"
                  :value="item.id" /></el-select
            ></el-form-item>
            <el-form-item v-if="form.type === 'LOST'" label="遗失时间填写方式" class="form-span">
              <el-radio-group v-model="useEstimatedTime">
                <el-radio-button :value="false">确定时间</el-radio-button>
                <el-radio-button :value="true">估计区间</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item v-if="isTimeRange" label="最早可能遗失时间" required>
              <el-date-picker
                v-model="form.occurredAtStart"
                type="datetime"
                value-format="YYYY-MM-DDTHH:mm:ss"
                placeholder="请选择区间起点"
                :disabled-date="disableFutureDate"
              />
            </el-form-item>
            <el-form-item
              :class="{ 'form-span': !isTimeRange }"
              :label="
                isTimeRange ? '最晚可能遗失时间' : form.type === 'LOST' ? '遗失时间' : '拾获时间'
              "
              required
            >
              <el-date-picker
                v-model="form.occurredAt"
                type="datetime"
                value-format="YYYY-MM-DDTHH:mm:ss"
                placeholder="请选择遗失或拾获时间"
                :disabled-date="disableFutureDate"
              />
            </el-form-item>
          </div>
        </section>
        <section class="surface publish-surface">
          <header class="publish-heading">
            <span class="step-number" aria-hidden="true">02</span>
            <div>
              <h2>描述与照片</h2>
              <p>写出可公开的特征，保留一项细节用于核验。</p>
            </div>
          </header>
          <el-form-item label="公开描述" required
            ><el-input
              v-model="form.description"
              type="textarea"
              :rows="4"
              maxlength="2000"
              show-word-limit
              placeholder="描述物品的外观、遗失或拾获情况"
          /></el-form-item>
          <el-form-item label="物品照片">
            <div class="photo-input">
              <div v-for="id in retained" :key="id" class="retained-photo">
                <img :src="photoUrl(id)" alt="已上传照片" /><button
                  type="button"
                  aria-label="移除照片"
                  @click="retained = retained.filter((value) => value !== id)"
                >
                  <el-icon><Close /></el-icon>
                </button>
              </div>
              <el-upload
                v-model:file-list="uploads"
                action="#"
                list-type="picture-card"
                :auto-upload="false"
                :limit="maxNewPhotos"
                accept="image/jpeg,image/png"
                :on-change="fileChanged"
                :on-exceed="exceed"
                :class="{ 'upload-full': uploads.length >= maxNewPhotos }"
                ><el-icon><Plus /></el-icon
              ></el-upload>
            </div>
            <p class="photo-tip">
              最多5张，每张10MB以内，支持 JPEG、PNG；请遮挡证件号码等个人信息。
            </p>
          </el-form-item>
          <el-form-item label="私密核验特征" class="verification-field"
            ><el-input
              v-model="form.privateFeature"
              type="textarea"
              :rows="3"
              maxlength="1000"
              show-word-limit
              placeholder="例如特殊划痕、内部配件等，仅本人和管理员可见"
          /></el-form-item>
        </section>
        <footer class="surface publish-actions">
          <span>审核通过后，信息会出现在公开列表并参与匹配。</span>
          <div>
            <el-button @click="router.push('/my-reports')">取消</el-button>
            <el-button type="primary" native-type="submit" :loading="saving" :disabled="loading"
              >提交审核</el-button
            >
          </div>
        </footer>
      </el-form>
    </div>
  </div>
</template>

<style scoped>
.publish-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 16px;
}
.publish-heading {
  display: flex;
  align-items: center;
  gap: 11px;
  margin-bottom: 18px;
}
.publish-heading h2 {
  font-size: 18px;
}
.publish-heading p {
  margin-top: 4px;
  color: var(--campus-muted);
  font-size: 13px;
  line-height: 1.5;
}
.step-number {
  display: grid;
  place-items: center;
  flex: 0 0 34px;
  height: 34px;
  border-radius: 9px;
  background: var(--campus-tint);
  color: var(--campus-accent);
  font-size: 13px;
  font-weight: 700;
}
.publish-surface {
  padding: clamp(15px, 2vw, 24px);
}
.verification-field {
  padding-top: 12px;
  border-top: 1px solid var(--campus-border);
}
.publish-actions {
  grid-column: 1 / -1;
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding-block: 12px;
}
.publish-actions > span {
  color: var(--campus-muted);
  font-size: 13px;
}
.publish-actions > div {
  margin-left: auto;
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 22px;
}
.form-span {
  grid-column: 1 / -1;
}
.form-grid :deep(.el-select),
.form-grid :deep(.el-date-editor) {
  width: 100%;
}
.photo-input {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  width: 100%;
}
.retained-photo {
  position: relative;
  width: 100px;
  height: 100px;
}
.retained-photo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 7px;
}
.retained-photo button {
  position: absolute;
  top: 4px;
  right: 4px;
  border: 0;
  background: #20283aca;
  color: white;
  border-radius: 50%;
  width: 25px;
  height: 25px;
  display: grid;
  place-items: center;
  cursor: pointer;
}
.photo-input :deep(.el-upload--picture-card),
.photo-input :deep(.el-upload-list__item) {
  width: 100px;
  height: 100px;
}
.upload-full :deep(.el-upload--picture-card) {
  display: none;
}
.photo-tip {
  font-size: 12px;
  color: #8490a5;
  line-height: 1.6;
}
@container workspace (max-width: 900px) {
  .publish-layout {
    grid-template-columns: 1fr;
  }
}
@container workspace (max-width: 480px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
