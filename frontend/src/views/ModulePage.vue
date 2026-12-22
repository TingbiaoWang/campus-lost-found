<script setup>
import { useRoute } from 'vue-router'
import { Tools } from '@element-plus/icons-vue'
const route = useRoute()
</script>
<template>
  <div>
    <div class="page-heading">
      <div>
        <h1>{{ route.meta.title }}</h1>
        <p>{{ route.meta.description }}</p>
      </div>
    </div>
    <section class="surface placeholder-surface">
      <div class="placeholder-icon">
        <el-icon><Tools /></el-icon>
      </div>
      <h2>模块建设中</h2>
      <p>{{ route.meta.description }} 业务功能将在后续开发阶段接入。</p>
      <el-button @click="$router.push('/home')" type="primary" plain>返回首页</el-button>
    </section>
  </div>
</template>
