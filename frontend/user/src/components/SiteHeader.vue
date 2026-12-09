<template>
  <header class="bg-white">
    <div class="mx-auto flex h-16 w-full max-w-[1200px] items-center gap-6 px-4">
      <RouterLink to="/" class="flex items-center gap-2">
        <span class="flex h-8 w-8 items-center justify-center rounded-lg bg-brand text-white">校</span>
        <span class="text-lg font-semibold text-gray-900">校园外卖</span>
      </RouterLink>

      <button class="hidden items-center gap-1 text-sm text-gray-600 md:flex" type="button">
        <span>{{ location }}</span>
        <span class="text-xs text-gray-400">▼</span>
      </button>

      <div class="flex flex-1 justify-center">
        <el-input
          v-model="keyword"
          placeholder="搜索商家、菜品，如：麻辣香锅"
          class="max-w-[420px]"
          clearable
          @keyup.enter="search"
        >
          <template #append>
            <el-button @click="search">搜索</el-button>
          </template>
        </el-input>
      </div>

      <div class="flex items-center gap-4">
        <RouterLink to="/assistant" class="text-sm text-gray-600 hover:text-brand">
          AI 助手
        </RouterLink>
        <RouterLink to="/cart" class="relative text-sm text-gray-600 hover:text-brand">
          购物车
          <span
            v-if="cartStore.totalQuantity > 0"
            class="absolute -right-3 -top-2 min-w-4 rounded-full bg-accent px-1 text-xs text-white"
          >
            {{ cartStore.totalQuantity }}
          </span>
        </RouterLink>
        <RouterLink to="/orders" class="text-sm text-gray-600 hover:text-brand">我的订单</RouterLink>
        <RouterLink v-if="!userStore.loggedIn" to="/login" class="text-sm text-brand">
          登录
        </RouterLink>
        <ThumbImage
          v-else
          :src="userStore.profile.avatarUrl"
          :name="userStore.profile.nickname"
          class="h-8 w-8"
        />
      </div>
    </div>
    <div class="h-px w-full bg-gray-200" />
  </header>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import ThumbImage from '@/components/ThumbImage.vue'
import { useCartStore } from '@/stores/cart'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const cartStore = useCartStore()
const userStore = useUserStore()
const location = ref('XX大学·紫荆公寓')
const keyword = ref('')

function search(): void {
  const value = keyword.value.trim()
  void router.push({ name: 'category', query: value ? { keyword: value } : {} })
}

onMounted(() => {
  if (!userStore.loaded) void userStore.load()
})
</script>
