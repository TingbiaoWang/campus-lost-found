<script setup>
import { useRoute } from 'vue-router'
import { Tools } from '@element-plus/icons-vue'
import PanelEmpty from '../components/common/PanelEmpty.vue'
const route = useRoute()
</script>
<template>
  <div class="reading-page">
    <div class="page-heading">
      <div>
        <h1>{{ route.meta.title }}</h1>
        <p>{{ route.meta.description }}</p>
      </div>
    </div>
    <PanelEmpty :icon="Tools" title="模块建设中" description="此功能尚未开放。">
      <el-button @click="$router.push('/home')" type="primary" link>返回首页</el-button>
    </PanelEmpty>
  </div>
</template>
