<template>
  <div class="mx-auto w-full max-w-[1200px] px-4 py-6">
    <div class="grid gap-4 lg:grid-cols-[200px_1fr]">
      <!-- 侧边菜单 -->
      <aside class="rounded-xl bg-white p-3 lg:self-start">
        <ul class="space-y-1">
          <li
            v-for="item in menus"
            :key="item.key"
            class="cursor-pointer rounded px-3 py-2 text-sm"
            :class="item.active ? 'bg-brand-light text-brand' : 'text-gray-600 hover:bg-gray-50'"
            @click="selectMenu(item)"
          >
            {{ item.label }}
          </li>
        </ul>
      </aside>

      <section class="space-y-4">
        <!-- 用户信息卡片 -->
        <div class="rounded-xl bg-white p-6">
          <div v-if="userStore.loggedIn" class="flex items-center gap-4">
            <ThumbImage
              :src="userStore.profile.avatarUrl"
              :name="userStore.profile.nickname"
              class="h-16 w-16"
            />
            <div>
              <p class="text-lg font-semibold text-gray-900">
                {{ userStore.profile.nickname }}
              </p>
              <p class="mt-1 text-sm text-gray-500">{{ maskPhone(userStore.profile.phone) }}</p>
            </div>
          </div>
          <div v-else class="flex items-center justify-between">
            <p class="text-sm text-gray-500">你还没有登录，登录后可查看订单与优惠券</p>
            <el-button type="primary" size="small" @click="login">登录</el-button>
          </div>
        </div>

        <!-- 数据概览 -->
        <div class="grid gap-4 rounded-xl bg-white p-6 md:grid-cols-3">
          <div>
            <p class="text-sm text-gray-500">累计订单</p>
            <p class="mt-1 text-xl font-semibold">{{ userStore.overview.orderCount }}</p>
          </div>
          <div>
            <p class="text-sm text-gray-500">累计消费</p>
            <p class="mt-1 text-xl font-semibold">
              {{ formatYuan(userStore.overview.totalAmountFen) }}
            </p>
          </div>
          <div>
            <p class="text-sm text-gray-500">优惠券</p>
            <p class="mt-1 text-xl font-semibold">{{ userStore.overview.couponCount }}</p>
          </div>
        </div>

        <!-- 常用功能 -->
        <div class="rounded-xl bg-white p-6">
          <p class="mb-4 font-semibold text-gray-900">常用功能</p>
          <div class="grid gap-3 md:grid-cols-4">
            <el-button @click="goOrders">我的订单</el-button>
            <el-button @click="goAddress">收货地址</el-button>
            <el-button @click="comingSoon">我的优惠券</el-button>
            <el-button @click="comingSoon">客服与帮助</el-button>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import ThumbImage from '@/components/ThumbImage.vue'
import { useUserStore } from '@/stores/user'
import { maskPhone } from '@/utils/format'
import { formatYuan } from '@/utils/money'

const router = useRouter()
const userStore = useUserStore()

const menus = ref([
  { key: 'orders', label: '我的订单', active: true },
  { key: 'address', label: '收货地址', active: false },
  { key: 'coupons', label: '优惠券', active: false },
  { key: 'help', label: '客服与帮助', active: false },
  { key: 'settings', label: '设置', active: false },
  { key: 'logout', label: '退出登录', active: false },
])

function setActive(key: string): void {
  menus.value.forEach((item) => (item.active = item.key === key))
}

async function selectMenu(item: { key: string }): Promise<void> {
  setActive(item.key)
  if (item.key === 'orders') void router.push({ name: 'orders' })
  else if (item.key === 'address') void router.push({ name: 'address' })
  else if (item.key === 'logout') {
    await userStore.logout()
    ElMessage.success('已退出登录')
    void router.push({ name: 'home' })
  } else comingSoon()
}

function comingSoon(): void {
  ElMessage.info('功能敬请期待')
}

function login(): void {
  void router.push({ name: 'login', query: { redirect: '/profile' } })
}

function goOrders(): void {
  setActive('orders')
  void router.push({ name: 'orders' })
}

function goAddress(): void {
  setActive('address')
  void router.push({ name: 'address' })
}

onMounted(() => {
  if (!userStore.loaded) void userStore.load()
})
</script>
