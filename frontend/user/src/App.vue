<template>
  <DefaultLayout>
    <RouterView />
  </DefaultLayout>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import DefaultLayout from '@/layouts/DefaultLayout.vue'
import { useCartStore } from '@/stores/cart'
import { AUTH_ENABLED, getToken } from '@/utils/auth'

const cartStore = useCartStore()

onMounted(() => {
  // 开启鉴权但还没登录时不要请求受保护的购物车接口，否则登录页会被 401 反复打扰
  if (!AUTH_ENABLED || getToken()) void cartStore.refresh()
})
</script>
