<template>
  <el-tag :type="tagType" effect="light" size="small">{{ text }}</el-tag>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { OrderStatus } from '@/types'
import { ORDER_STATUS_TEXT } from '@/utils/order'

const props = defineProps<{ status: OrderStatus }>()

const text = computed(() => ORDER_STATUS_TEXT[props.status] ?? props.status)

const tagType = computed<'primary' | 'success' | 'warning' | 'info' | 'danger'>(() => {
  switch (props.status) {
    case 'PENDING_PAY':
      return 'warning'
    case 'PENDING_ACCEPT':
    case 'ACCEPTED':
    case 'DELIVERING':
      return 'primary'
    case 'COMPLETED':
      return 'success'
    case 'CANCELED':
    default:
      return 'info'
  }
})
</script>
