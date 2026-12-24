<script setup>
import { onUnmounted, reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, Location, CircleCheck, User, Lock } from '@element-plus/icons-vue'
import { session, signIn } from '../stores/session'
import { preferences } from '../stores/preferences'
import { authApi } from '../api/auth'
import BrandLogo from '../components/common/BrandLogo.vue'
import { USERNAME_MAX_LENGTH, validateUsername } from '../utils/username'

const router = useRouter()
const route = useRoute()
const mode = ref('login')
const pending = ref(false)
const form = reactive({ username: '', password: '', email: '', verificationCode: '' })
const sendingCode = ref(false)
const codeCountdown = ref(0)
let codeTimer = null

function startCountdown(seconds) {
  clearInterval(codeTimer)
  const deadline = Date.now() + seconds * 1000
  codeCountdown.value = seconds
  codeTimer = setInterval(() => {
    codeCountdown.value = Math.max(0, Math.ceil((deadline - Date.now()) / 1000))
    if (!codeCountdown.value) clearInterval(codeTimer)
  }, 1000)
}

onUnmounted(() => clearInterval(codeTimer))

function validEmail(email) {
  return email.length <= 150 && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)
}

async function sendCode() {
  if (sendingCode.value || codeCountdown.value > 0) return
  const email = form.email.trim().toLowerCase()
  if (!validEmail(email)) {
    ElMessage.warning('请输入有效的邮箱地址')
    return
  }
  sendingCode.value = true
  try {
    const result = await authApi.sendRegistrationCode(email)
    ElMessage.success('验证码已发送，请查收邮箱')
    startCountdown(result.retryAfterSeconds)
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    sendingCode.value = false
  }
}

function toggleMode() {
  mode.value = mode.value === 'login' ? 'register' : 'login'
  form.password = ''
  form.verificationCode = ''
}

async function submit() {
  if (pending.value) return
  if (!form.username.trim() || !form.password) {
    ElMessage.warning('请填写必填项')
    return
  }
  const username = form.username.trim()
  const usernameError = mode.value === 'register' ? validateUsername(username) : ''
  if (usernameError) {
    ElMessage.warning(usernameError)
    return
  }
  const email = form.email.trim().toLowerCase()
  const verificationCode = form.verificationCode.trim()
  if (mode.value === 'register') {
    if (!validEmail(email)) {
      ElMessage.warning('请输入有效的邮箱地址')
      return
    }
    if (!/^[0-9]{6}$/.test(verificationCode)) {
      ElMessage.warning('请输入6位邮箱验证码')
      return
    }
  }
  pending.value = true
  try {
    if (mode.value === 'register') {
      await authApi.register({ username, email, verificationCode, password: form.password })
      ElMessage.success('注册成功，请登录')
      mode.value = 'login'
      form.password = ''
      form.verificationCode = ''
    } else {
      await signIn({ username, password: form.password })
      const requestedPath =
        typeof route.query.redirect === 'string' &&
        route.query.redirect.startsWith('/') &&
        !route.query.redirect.startsWith('//') &&
        !route.query.redirect.includes('\\')
          ? router.resolve(route.query.redirect)
          : null
      const destination =
        requestedPath?.meta.title &&
        !requestedPath.meta.public &&
        (!requestedPath.meta.admin || session.user?.role === 'ADMIN')
          ? requestedPath.fullPath
          : preferences.startPage
      await router.replace(destination)
    }
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    pending.value = false
  }
}
</script>

<template>
  <main class="login-screen">
    <div class="login-shell">
      <section class="login-brand">
        <div class="brand-mark large">
          <BrandLogo />
        </div>
        <div class="login-brand-content">
          <h1>校园失物<br />招领系统</h1>
          <p class="brand-subtitle">让每一件遗失的物品，都有回家的机会。</p>
          <div class="login-feature">
            <el-icon><Location /></el-icon><span>校园地点 · 统一检索</span>
          </div>
          <div class="login-feature">
            <el-icon><Search /></el-icon><span>智能匹配 · 快速找回</span>
          </div>
          <div class="login-feature">
            <el-icon><CircleCheck /></el-icon><span>认领核验 · 安全交接</span>
          </div>
        </div>
        <p class="login-footnote">CAMPUS LOST & FOUND</p>
      </section>
      <section class="login-form">
        <h2>{{ mode === 'login' ? '欢迎回来' : '创建账号' }}</h2>
        <p class="muted">
          {{ mode === 'login' ? '登录账号，进入校园失物招领平台' : '注册后即可发布和认领失物' }}
        </p>
        <el-form label-position="top" @submit.prevent="submit">
          <el-form-item label="用户名" required>
            <el-input
              v-model="form.username"
              :placeholder="mode === 'register' ? '至少2个字符，须包含文字或字母' : '请输入用户名'"
              :maxlength="USERNAME_MAX_LENGTH"
              :prefix-icon="User"
              size="large"
              autocomplete="username"
            />
          </el-form-item>
          <el-form-item v-if="mode === 'register'" label="邮箱" required>
            <el-input
              v-model="form.email"
              placeholder="请输入邮箱地址"
              size="large"
              maxlength="150"
              autocomplete="email"
              :disabled="sendingCode"
            >
              <template #append>
                <el-button
                  :loading="sendingCode"
                  :disabled="!form.email.trim() || codeCountdown > 0"
                  @click="sendCode"
                >
                  {{ codeCountdown > 0 ? `${codeCountdown}秒后重发` : '发送验证码' }}
                </el-button>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item v-if="mode === 'register'" label="邮箱验证码" required>
            <el-input
              v-model="form.verificationCode"
              placeholder="请输入6位数字验证码"
              maxlength="6"
              inputmode="numeric"
              autocomplete="one-time-code"
              size="large"
            />
          </el-form-item>
          <el-form-item label="密码" required>
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入密码"
              :prefix-icon="Lock"
              size="large"
              :autocomplete="mode === 'login' ? 'current-password' : 'new-password'"
            />
          </el-form-item>
          <el-button
            native-type="submit"
            type="primary"
            size="large"
            class="primary-gradient login-submit"
            :loading="pending"
            >{{ mode === 'login' ? '登录' : '注册' }}</el-button
          >
        </el-form>
        <div class="login-switch">
          {{ mode === 'login' ? '还没有账号？' : '已有账号？' }}
          <el-button link type="primary" @click="toggleMode">{{
            mode === 'login' ? '立即注册' : '返回登录'
          }}</el-button>
        </div>
      </section>
    </div>
  </main>
</template>
