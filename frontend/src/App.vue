<script setup>
import { watch } from 'vue'
import { preferences } from './stores/preferences'

watch(
  () => preferences.theme,
  (theme) => {
    document.documentElement.dataset.theme = theme
  },
  { immediate: true, flush: 'sync' },
)
</script>

<template><router-view /></template>
