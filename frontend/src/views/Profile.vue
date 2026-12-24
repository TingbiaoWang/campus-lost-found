<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'
import { session } from '../stores/session'
import { usersApi } from '../api/users'
import AppearanceSettings from '../components/profile/AppearanceSettings.vue'

const route = useRoute()
const activeTab = ref(route.query.tab === 'appearance' ? 'appearance' : 'details')
const profile = reactive({ displayName: session.user.displayName, email: session.user.email || '' })
const password = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const saving = ref(false)
const changing = ref(false)
async function saveProfile() {
  saving.value = true
  try {
    session.user = await usersApi.updateProfile(profile)
    ElMessage.success('资料已更新')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}
async function changePassword() {
  if (!password.newPassword || password.confirmPassword !== password.newPassword) {
    ElMessage.warning('两次新密码不一致')
    return
  }
  changing.value = true
  try {
    await usersApi.changePassword({
      oldPassword: password.oldPassword,
      newPassword: password.newPassword,
    })
    Object.assign(password, { oldPassword: '', newPassword: '', confirmPassword: '' })
    ElMessage.success('密码修改成功')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    changing.value = false
  }
}
</script>
<template>
  <div>
    <div class="page-heading">
      <div>
        <h1>个人中心</h1>
        <p>管理个人资料、账户安全和界面偏好。</p>
      </div>
    </div>
    <div class="profile-stack">
      <section class="surface profile-summary" aria-label="账户概览">
        <div class="profile-avatar">{{ session.user.displayName?.slice(0, 1) || '用' }}</div>
        <div class="account-copy">
          <h2>{{ session.user.displayName }}</h2>
          <p v-if="session.user.username !== session.user.displayName" class="muted">
            {{ session.user.username }}
          </p>
        </div>
        <el-tag round>{{ session.user.role === 'ADMIN' ? '系统管理员' : '普通用户' }}</el-tag>
      </section>
      <section class="surface profile-content">
        <el-tabs v-model="activeTab">
          <el-tab-pane label="账户资料" name="details">
            <el-form class="profile-form" label-position="top" @submit.prevent="saveProfile">
              <el-form-item label="用户名">
                <el-input :model-value="session.user.username" disabled />
              </el-form-item>
              <el-form-item label="显示名称"
                ><el-input v-model="profile.displayName"
              /></el-form-item>
              <el-form-item label="邮箱"><el-input v-model="profile.email" /></el-form-item>
              <div class="profile-actions">
                <el-button type="primary" native-type="submit" :loading="saving"
                  >保存资料</el-button
                >
              </div>
            </el-form>
          </el-tab-pane>
          <el-tab-pane label="账户安全" name="security" lazy>
            <el-form class="profile-form" label-position="top" @submit.prevent="changePassword">
              <el-form-item label="原密码">
                <el-input
                  v-model="password.oldPassword"
                  type="password"
                  autocomplete="current-password"
                  show-password
                />
              </el-form-item>
              <el-form-item label="新密码">
                <el-input
                  v-model="password.newPassword"
                  type="password"
                  autocomplete="new-password"
                  show-password
                  placeholder="至少8个字符"
                />
              </el-form-item>
              <el-form-item label="确认新密码">
                <el-input
                  v-model="password.confirmPassword"
                  type="password"
                  autocomplete="new-password"
                  show-password
                />
              </el-form-item>
              <div class="profile-actions">
                <el-button type="primary" native-type="submit" :loading="changing"
                  >修改密码</el-button
                >
              </div>
            </el-form>
          </el-tab-pane>
          <el-tab-pane label="个性化设置" name="appearance" lazy>
            <AppearanceSettings />
          </el-tab-pane>
        </el-tabs>
      </section>
    </div>
  </div>
</template>

<style scoped>
.profile-stack {
  display: grid;
  gap: 16px;
}
.profile-summary {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px 15px;
  background: linear-gradient(105deg, var(--campus-tint), var(--campus-surface) 74%);
}
.profile-avatar {
  display: grid;
  place-items: center;
  width: 52px;
  height: 52px;
  flex-shrink: 0;
  border-radius: 14px;
  background: var(--campus-gradient);
  color: #fff;
  font-size: 23px;
  font-weight: 700;
}
.account-copy {
  flex: 1 1 120px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.profile-summary h2 {
  font-size: 19px;
}
.account-copy p {
  margin-top: 3px;
  font-size: 13px;
}
.profile-content :deep(.el-tabs__item) {
  padding: 0 clamp(10px, 2vw, 20px);
}
.profile-form {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 9px 16px;
  padding-top: 8px;
}
.profile-form :deep(.el-form-item) {
  margin: 0;
}
.profile-actions {
  display: flex;
  justify-content: flex-end;
  grid-column: 1 / -1;
  margin-top: 7px;
  padding-top: 14px;
  border-top: 1px solid var(--campus-border);
}
@container workspace (max-width: 680px) {
  .profile-form {
    grid-template-columns: 1fr;
  }
}
</style>
