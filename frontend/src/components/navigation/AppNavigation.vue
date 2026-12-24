<script setup>
import { useRoute } from 'vue-router'

defineProps({
  groups: { type: Array, required: true },
  collapsed: { type: Boolean, default: false },
  appearance: { type: String, default: 'dark' },
})

const emit = defineEmits(['select'])
const route = useRoute()
</script>

<template>
  <nav class="navigation" :data-sidebar="appearance" aria-label="主导航">
    <el-menu
      :default-active="route.path"
      :collapse="collapsed"
      :collapse-transition="false"
      router
      class="sidebar-menu"
      @select="emit('select')"
    >
      <el-menu-item-group
        v-for="group in groups"
        :key="group.label"
        :title="collapsed ? '' : group.label"
      >
        <el-menu-item
          v-for="item in group.items"
          :key="item.path"
          :index="item.path"
          :aria-current="route.path === item.path ? 'page' : undefined"
          :aria-label="item.title"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <template #title>{{ item.title }}</template>
        </el-menu-item>
      </el-menu-item-group>
    </el-menu>
  </nav>
</template>
