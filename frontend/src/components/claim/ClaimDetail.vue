<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { claimsApi } from '../../api/claims'
import { claimStatuses } from '../../config/claims'
import { dateText } from '../../config/reports'
import { session } from '../../stores/session'

const open = defineModel({ type: Boolean, default: false })
const props = defineProps({
  claimId: { type: Number, required: true },
  admin: { type: Boolean, default: false },
})
const emit = defineEmits(['changed'])
const claim = ref(null)
const messages = ref([])
const loading = ref(false)
const saving = ref(false)
const message = ref('')
const decisionOpen = ref(false)
const decision = reactive({ handoverLocation: '', handoverAt: '' })
const me = computed(() => session.user?.id)
const isClaimant = computed(() => claim.value?.claimantId === me.value)
const isFinder = computed(() => claim.value?.finderId === me.value)
const canMessage = computed(
  () => !props.admin && ['PENDING', 'ACCEPTED', 'DISPUTED'].includes(claim.value?.status),
)
const confirmedByMe = computed(() =>
  isClaimant.value ? claim.value?.claimantConfirmed : claim.value?.finderConfirmed,
)
let sequence = 0

async function load() {
  const id = ++sequence
  loading.value = true
  try {
    const [details, conversation] = await Promise.all([
      claimsApi.detail(props.claimId, props.admin),
      claimsApi.messages(props.claimId, props.admin),
    ])
    if (id === sequence) {
      claim.value = details
      messages.value = conversation
    }
  } catch (error) {
    if (id === sequence) ElMessage.error(error.message)
  } finally {
    if (id === sequence) loading.value = false
  }
}
watch(
  () => [open.value, props.claimId],
  ([visible]) => {
    if (!visible) {
      sequence += 1
      return
    }
    claim.value = null
    messages.value = []
    message.value = ''
    decisionOpen.value = false
    load()
  },
  { immediate: true },
)

async function run(action, success) {
  if (saving.value) return false
  saving.value = true
  try {
    await action()
    ElMessage.success(success)
    if (props.admin) open.value = false
    else await load()
    emit('changed')
    return true
  } catch (error) {
    ElMessage.error(error.message)
    return false
  } finally {
    saving.value = false
  }
}
function openDecision() {
  Object.assign(decision, { handoverLocation: '', handoverAt: '' })
  decisionOpen.value = true
}
async function accept() {
  if (!decision.handoverLocation.trim() || !decision.handoverAt) {
    ElMessage.warning('请填写交接地点和时间')
    return
  }
  if (
    await run(() => claimsApi.decide(props.claimId, { accepted: true, ...decision }), '申请已通过')
  ) {
    decisionOpen.value = false
  }
}
async function withReason(title, action, success) {
  if (saving.value) return
  let reason
  try {
    const result = await ElMessageBox.prompt('请填写具体说明。', title, {
      inputType: 'textarea',
      inputValidator: (value) => (!!value?.trim() && value.length <= 500) || '请填写1至500个字符',
    })
    reason = result.value.trim()
  } catch {
    return
  }
  await run(() => action(reason), success)
}
async function confirmHandover() {
  try {
    await ElMessageBox.confirm('请在实际交付或收到物品后确认。', '确认交接', { type: 'warning' })
  } catch {
    return
  }
  await run(() => claimsApi.confirm(props.claimId), '交接确认已记录')
}
async function sendMessage() {
  const content = message.value.trim()
  if (!content) return
  if (await run(() => claimsApi.message(props.claimId, content), '留言已发送')) message.value = ''
}
</script>

<template>
  <el-dialog v-model="open" title="认领详情" width="720px" destroy-on-close>
    <div v-loading="loading" class="claim-detail">
      <template v-if="claim">
        <div class="claim-heading">
          <h2>{{ claim.foundTitle }}</h2>
          <el-tag :type="claimStatuses[claim.status]?.color">{{
            claimStatuses[claim.status]?.label
          }}</el-tag>
        </div>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="申请人">{{ claim.claimantName }}</el-descriptions-item>
          <el-descriptions-item label="拾获者">{{ claim.finderName }}</el-descriptions-item>
          <el-descriptions-item label="关联寻物">{{
            claim.lostTitle || '未关联'
          }}</el-descriptions-item>
          <el-descriptions-item label="申请时间">{{
            dateText(claim.createdAt)
          }}</el-descriptions-item>
          <template v-if="claim.handoverAt">
            <el-descriptions-item label="交接地点">{{
              claim.handoverLocation
            }}</el-descriptions-item>
            <el-descriptions-item label="交接时间">{{
              dateText(claim.handoverAt)
            }}</el-descriptions-item>
            <el-descriptions-item label="申请人确认">{{
              claim.claimantConfirmed ? '已确认' : '待确认'
            }}</el-descriptions-item>
            <el-descriptions-item label="拾获者确认">{{
              claim.finderConfirmed ? '已确认' : '待确认'
            }}</el-descriptions-item>
          </template>
        </el-descriptions>
        <h3>认领证明</h3>
        <p class="claim-text">{{ claim.proof }}</p>
        <template v-if="claim.finderVerificationFeature">
          <h3>拾获者保留的私密特征</h3>
          <p class="claim-text">{{ claim.finderVerificationFeature }}</p>
        </template>
        <template v-if="claim.responseReason"
          ><h3>处理说明</h3>
          <p class="claim-text">{{ claim.responseReason }}</p></template
        >
        <h3>交接留言</h3>
        <ul v-if="messages.length" class="claim-messages">
          <li v-for="entry in messages" :key="entry.id">
            <div>
              <strong>{{ entry.senderName }}</strong
              ><time>{{ dateText(entry.createdAt) }}</time>
            </div>
            <p>{{ entry.content }}</p>
          </li>
        </ul>
        <p v-else class="muted no-messages">暂无留言</p>
        <div v-if="canMessage" class="message-form">
          <el-input
            v-model="message"
            type="textarea"
            :rows="2"
            maxlength="1000"
            placeholder="与对方沟通认领或交接信息"
          />
          <el-button :loading="saving" :disabled="!message.trim()" @click="sendMessage"
            >发送</el-button
          >
        </div>
      </template>
    </div>
    <template #footer>
      <el-button @click="open = false">关闭</el-button>
      <template v-if="admin && claim?.status === 'DISPUTED'">
        <el-button
          :loading="saving"
          @click="
            withReason(
              '取消交接',
              (reason) => claimsApi.resolve(claimId, false, reason),
              '争议已处理',
            )
          "
          >取消交接</el-button
        >
        <el-button
          type="primary"
          :loading="saving"
          @click="
            withReason(
              '确认归还完成',
              (reason) => claimsApi.resolve(claimId, true, reason),
              '争议已处理',
            )
          "
          >确认归还完成</el-button
        >
      </template>
      <template v-if="!admin && claim?.status === 'PENDING'">
        <el-button
          v-if="isClaimant"
          :loading="saving"
          @click="
            withReason('取消申请', (reason) => claimsApi.cancel(claimId, reason), '申请已取消')
          "
          >取消申请</el-button
        >
        <template v-if="isFinder">
          <el-button
            type="danger"
            plain
            :loading="saving"
            @click="
              withReason(
                '拒绝申请',
                (reason) => claimsApi.decide(claimId, { accepted: false, reason }),
                '申请已拒绝',
              )
            "
            >拒绝</el-button
          >
          <el-button type="primary" :disabled="saving" @click="openDecision"
            >通过并约定交接</el-button
          >
        </template>
      </template>
      <template v-if="!admin && claim?.status === 'ACCEPTED'">
        <el-button
          v-if="!claim.claimantConfirmed && !claim.finderConfirmed"
          :loading="saving"
          @click="
            withReason('取消交接', (reason) => claimsApi.cancel(claimId, reason), '交接已取消')
          "
          >取消交接</el-button
        >
        <el-button
          type="warning"
          plain
          :loading="saving"
          @click="
            withReason('提交交接争议', (reason) => claimsApi.dispute(claimId, reason), '争议已提交')
          "
          >提交争议</el-button
        >
        <el-button
          type="primary"
          :disabled="confirmedByMe"
          :loading="saving"
          @click="confirmHandover"
          >{{ confirmedByMe ? '你已确认' : '确认实际交接' }}</el-button
        >
      </template>
    </template>
  </el-dialog>
  <el-dialog v-model="decisionOpen" title="约定交接" width="480px" append-to-body>
    <el-form label-position="top">
      <el-form-item label="交接地点" required
        ><el-input
          v-model="decision.handoverLocation"
          maxlength="150"
          placeholder="例如图书馆服务台"
      /></el-form-item>
      <el-form-item label="交接时间" required
        ><el-date-picker
          v-model="decision.handoverAt"
          type="datetime"
          value-format="YYYY-MM-DDTHH:mm:ss"
          placeholder="请选择时间"
      /></el-form-item>
    </el-form>
    <template #footer
      ><el-button @click="decisionOpen = false">取消</el-button
      ><el-button type="primary" :loading="saving" @click="accept">确认通过</el-button></template
    >
  </el-dialog>
</template>

<style scoped>
.claim-detail {
  min-height: 140px;
}
.claim-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}
.claim-heading h2 {
  font-size: 20px;
  overflow-wrap: anywhere;
}
h3 {
  font-size: 15px;
  margin: 16px 0 8px;
}
.claim-text,
.claim-messages p {
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  line-height: 1.7;
}
.claim-messages {
  padding: 0;
  margin: 0 0 10px;
  list-style: none;
  max-height: 220px;
  overflow: auto;
}
.claim-messages li {
  background: #f6f7fb;
  padding: 10px 12px;
  margin-bottom: 8px;
  border-radius: 8px;
}
.claim-messages li div {
  display: flex;
  justify-content: space-between;
  gap: 8px;
}
time {
  color: #718096;
  font-size: 12px;
}
.no-messages {
  margin-bottom: 10px;
}
.message-form {
  display: flex;
  align-items: flex-end;
  gap: 10px;
}
</style>
