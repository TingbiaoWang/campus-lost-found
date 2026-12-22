<script setup>
import { computed } from 'vue'
import { reportStatuses } from '../../config/reports'
const props = defineProps({ status: { type: String, required: true } })
const option = computed(
  () => reportStatuses[props.status] || { label: props.status, color: 'info' },
)
</script>

<template>
  <el-tag :type="option.color" effect="light">{{ option.label }}</el-tag>
</template>
