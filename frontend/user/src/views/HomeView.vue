<template>
  <div class="mx-auto w-full max-w-[1200px] space-y-6 px-4 py-6">
    <!-- 搜索区 -->
    <section class="rounded-xl bg-white p-6">
      <p class="text-lg font-semibold text-gray-900">
        今天吃点什么？校园好店 30 分钟送到宿舍
      </p>
      <div class="mt-4 flex gap-2">
        <el-input
          v-model="keyword"
          size="large"
          placeholder="搜索商家、菜品，如：麻辣香锅"
          @keyup.enter="search"
        />
        <el-button size="large" type="primary" @click="search">搜索</el-button>
      </div>
      <div class="mt-3 flex flex-wrap items-center gap-2 text-sm">
        <span class="text-gray-500">热门搜索</span>
        <el-tag
          v-for="word in hotKeywords"
          :key="word"
          size="small"
          effect="plain"
          class="cursor-pointer"
          @click="searchKeyword(word)"
        >
          {{ word }}
        </el-tag>
      </div>
    </section>

    <!-- 分类快捷入口 -->
    <section class="rounded-xl bg-white p-6">
      <div class="mb-4 flex items-center justify-between">
        <p class="font-semibold text-gray-900">分类快捷入口</p>
        <RouterLink to="/category" class="text-sm text-brand">全部分类</RouterLink>
      </div>
      <div v-if="loading" class="grid grid-cols-5 gap-3 md:grid-cols-10">
        <div v-for="i in 10" :key="i" class="h-20 animate-pulse rounded-lg bg-gray-100" />
      </div>
      <div v-else class="grid grid-cols-5 gap-3 md:grid-cols-10">
        <button
          v-for="category in categories"
          :key="category.id"
          type="button"
          class="flex flex-col items-center gap-2 rounded-lg p-3 text-sm text-gray-700 hover:bg-brand-light"
          @click="goCategory(category.id)"
        >
          <ThumbImage :name="category.name" class="h-10 w-10" />
          <span>{{ category.name }}</span>
        </button>
      </div>
    </section>

    <!-- 活动 Banner -->
    <section class="grid gap-4 lg:grid-cols-3">
      <div class="lg:col-span-2">
        <el-carousel v-if="banners.length" height="168px" class="overflow-hidden rounded-xl">
          <el-carousel-item v-for="banner in banners" :key="banner.id">
            <div class="flex h-full flex-col justify-center bg-brand px-8 text-white">
              <span class="mb-2 w-fit rounded-full bg-white/20 px-2 py-0.5 text-xs">
                {{ banner.tagText }}
              </span>
              <p class="text-2xl font-semibold">{{ banner.title }}</p>
              <p class="mt-1 text-sm text-white/80">{{ banner.subtitle }}</p>
              <el-button
                class="mt-3 w-fit"
                size="small"
                :disabled="banner.claimed"
                @click="claim(banner)"
              >
                {{ banner.claimed ? '已领取' : banner.buttonText }}
              </el-button>
            </div>
          </el-carousel-item>
        </el-carousel>
        <SkeletonBlock v-else :rows="2" />
      </div>
      <div class="grid gap-4">
        <div
          v-for="banner in sideBanners"
          :key="banner.id"
          class="flex flex-col justify-center rounded-xl bg-accent-light px-6 py-5"
        >
          <p class="font-semibold text-accent">{{ banner.title }}</p>
          <p class="mt-1 text-xs text-gray-600">{{ banner.subtitle }}</p>
          <el-button
            class="mt-2 w-fit"
            size="small"
            :disabled="banner.claimed"
            @click="claim(banner)"
          >
            {{ banner.claimed ? '已领取' : banner.buttonText }}
          </el-button>
        </div>
      </div>
    </section>

    <!-- 限时优惠 -->
    <section class="rounded-xl bg-white p-6">
      <div class="mb-4 flex items-center justify-between">
        <p class="font-semibold text-gray-900">限时优惠</p>
        <div class="flex items-center gap-3">
          <span v-if="countdown" class="rounded-full bg-accent-light px-3 py-1 text-xs text-accent">
            距结束 {{ countdown }}
          </span>
          <RouterLink to="/category" class="text-sm text-brand">查看更多</RouterLink>
        </div>
      </div>
      <div v-if="loading" class="grid gap-4 md:grid-cols-4">
        <SkeletonBlock v-for="i in 4" :key="i" :rows="1" />
      </div>
      <div v-else class="grid gap-4 md:grid-cols-4">
        <div
          v-for="sale in flashSales"
          :key="sale.id"
          class="cursor-pointer rounded-lg border border-gray-100 p-3 hover:border-brand"
          @click="goShop(sale.shopId)"
        >
          <ThumbImage :src="sale.imageUrl" :name="sale.dishName" class="mb-2 h-24 w-full" />
          <p class="truncate text-sm font-medium">{{ sale.dishName }}</p>
          <p class="mt-1 text-xs text-gray-500">{{ sale.shopName }}</p>
          <p class="mt-1">
            <span class="text-accent">{{ formatYuan(sale.priceFen) }}</span>
            <span class="ml-1 text-xs text-gray-400 line-through">
              {{ formatYuan(sale.originalPriceFen) }}
            </span>
          </p>
        </div>
      </div>
    </section>

    <!-- 推荐商家 -->
    <section class="rounded-xl bg-white p-6">
      <div class="mb-4 flex flex-wrap items-center justify-between gap-3">
        <p class="font-semibold text-gray-900">推荐商家</p>
        <el-radio-group v-model="sort" size="small" @change="loadShops">
          <el-radio-button value="recommend">综合推荐</el-radio-button>
          <el-radio-button value="sales">销量优先</el-radio-button>
          <el-radio-button value="rating">评分优先</el-radio-button>
          <el-radio-button value="distance">距离最近</el-radio-button>
        </el-radio-group>
      </div>
      <div v-if="loading" class="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        <SkeletonBlock v-for="i in 6" :key="i" :rows="1" />
      </div>
      <EmptyState
        v-else-if="shops.length === 0"
        title="暂无商家"
        description="换个关键词或分类试试"
        button-text="去逛逛"
        @action="goCategory(10)"
      />
      <div v-else class="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        <ShopCard v-for="shop in shops" :key="shop.id" :shop="shop" />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import ShopCard from '@/components/ShopCard.vue'
import SkeletonBlock from '@/components/SkeletonBlock.vue'
import EmptyState from '@/components/EmptyState.vue'
import ThumbImage from '@/components/ThumbImage.vue'
import { getCategories, getHotKeywords, getShops } from '@/api/catalog'
import { claimPromotion, getBanners, getFlashSales } from '@/api/promotion'
import type { Category, FlashSale, Promotion, Shop, ShopSort } from '@/types'
import { formatCountdown } from '@/utils/format'
import { formatYuan } from '@/utils/money'

const router = useRouter()

const keyword = ref('')
const hotKeywords = ref<string[]>([])
const categories = ref<Category[]>([])
const banners = ref<Promotion[]>([])
const flashSales = ref<FlashSale[]>([])
const shops = ref<Shop[]>([])
const sort = ref<ShopSort>('recommend')
const loading = ref(true)
const countdown = ref('')
let timer: number | undefined

const sideBanners = computed(() => banners.value.slice(1, 3))

function parseTime(text: string): number {
  return new Date(text.replace(/-/g, '/')).getTime()
}

async function loadShops(): Promise<void> {
  const result = await getShops({ sort: sort.value, pageSize: 6 })
  shops.value = result.list
}

function search(): void {
  void router.push({
    name: 'category',
    query: keyword.value.trim() ? { keyword: keyword.value.trim() } : {},
  })
}

function searchKeyword(word: string): void {
  keyword.value = word
  search()
}

function goCategory(categoryId: number): void {
  void router.push({ name: 'category', query: categoryId === 10 ? {} : { categoryId } })
}

function goShop(shopId: number): void {
  void router.push({ name: 'shop', params: { id: shopId } })
}

async function claim(banner: Promotion): Promise<void> {
  await claimPromotion(banner.id)
  banner.claimed = true
  ElMessage.success('领取成功')
}

onMounted(async () => {
  loading.value = true
  try {
    const [categoryList, words, bannerList, saleList] = await Promise.all([
      getCategories(),
      getHotKeywords(),
      getBanners(),
      getFlashSales(),
    ])
    categories.value = categoryList
    hotKeywords.value = words
    banners.value = bannerList
    flashSales.value = saleList
    await loadShops()
  } finally {
    loading.value = false
  }

  const endTime = flashSales.value[0]?.endTime
  if (endTime) {
    timer = window.setInterval(() => {
      const remain = parseTime(endTime) - Date.now()
      countdown.value = remain > 0 ? formatCountdown(remain) : '活动已结束'
    }, 1000)
  }
})

onUnmounted(() => {
  if (timer) window.clearInterval(timer)
})
</script>
