<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { session } from '../stores/session'
import { usersApi } from '../api/users'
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
        <p>维护个人资料和账户安全。</p>
      </div>
    </div>
    <div class="profile-grid">
      <section class="surface profile-summary">
        <div class="profile-avatar">{{ session.user.displayName.slice(0, 1) }}</div>
        <h2>{{ session.user.displayName }}</h2>
        <p class="muted">{{ session.user.username }}</p>
        <el-tag>{{ session.user.role === 'ADMIN' ? '系统管理员' : '普通用户' }}</el-tag>
      </section>
      <section class="surface">
        <div class="section-heading"><h2>基本信息</h2></div>
        <el-form label-position="top"
          ><el-form-item label="用户名"
            ><el-input :model-value="session.user.username" disabled /></el-form-item
          ><el-form-item label="姓名或昵称"><el-input v-model="profile.displayName" /></el-form-item
          ><el-form-item label="邮箱"><el-input v-model="profile.email" /></el-form-item
          ><el-button type="primary" :loading="saving" @click="saveProfile"
            >保存资料</el-button
          ></el-form
        >
      </section>
      <section class="surface">
        <div class="section-heading"><h2>修改密码</h2></div>
        <el-form label-position="top"
          ><el-form-item label="原密码"
            ><el-input v-model="password.oldPassword" type="password" show-password /></el-form-item
          ><el-form-item label="新密码"
            ><el-input
              v-model="password.newPassword"
              type="password"
              show-password
              placeholder="至少8个字符" /></el-form-item
          ><el-form-item label="确认新密码"
            ><el-input
              v-model="password.confirmPassword"
              type="password"
              show-password /></el-form-item
          ><el-button type="primary" :loading="changing" @click="changePassword"
            >修改密码</el-button
          ></el-form
        >
      </section>
    </div>
  </div>
</template>
