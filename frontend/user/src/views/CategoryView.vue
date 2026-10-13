<template>
  <div class="mx-auto w-full max-w-[1200px] px-4 py-6">
    <div class="mb-4 flex flex-wrap items-center justify-between gap-3 rounded-xl bg-white p-4">
      <div class="flex items-center gap-3">
        <span class="text-lg font-semibold text-gray-900">分类商家</span>
        <el-input
          v-model="keyword"
          class="w-64"
          placeholder="搜索商家、菜品"
          clearable
          @keyup.enter="load"
        />
      </div>
      <span class="text-sm text-gray-500">共 {{ total }} 家商家</span>
    </div>

    <div class="grid gap-4 lg:grid-cols-[220px_1fr]">
      <!-- 左侧筛选 -->
      <aside class="rounded-xl bg-white p-4">
        <p class="mb-3 text-sm font-semibold text-gray-800">全部分类</p>
        <ul class="space-y-1">
          <li
            v-for="category in categories"
            :key="category.id"
            class="cursor-pointer rounded px-3 py-2 text-sm"
            :class="
              categoryId === category.id
                ? 'bg-brand-light text-brand'
                : 'text-gray-600 hover:bg-gray-50'
            "
            @click="pickCategory(category.id)"
          >
            {{ category.name }}
          </li>
        </ul>

        <p class="mb-3 mt-6 text-sm font-semibold text-gray-800">筛选</p>
        <el-checkbox v-model="hasPromotion" @change="load">有优惠活动</el-checkbox>
        <p class="mt-4 text-xs text-gray-500">最低评分</p>
        <el-radio-group v-model="minRating" size="small" class="mt-2" @change="load">
          <el-radio-button :value="0">不限</el-radio-button>
          <el-radio-button :value="4.5">4.5+</el-radio-button>
          <el-radio-button :value="4.8">4.8+</el-radio-button>
        </el-radio-group>
        <p class="mt-4 text-xs text-gray-500">配送费上限</p>
        <el-radio-group v-model="maxDeliveryFeeFen" size="small" class="mt-2" @change="load">
          <el-radio-button :value="99999">不限</el-radio-button>
          <el-radio-button :value="200">¥2 内</el-radio-button>
          <el-radio-button :value="300">¥3 内</el-radio-button>
        </el-radio-group>
        <el-button class="mt-5 w-full" size="small" @click="resetFilters">清空筛选</el-button>
      </aside>

      <!-- 右侧列表 -->
      <section>
        <div v-if="loading" class="grid gap-4 md:grid-cols-2">
          <SkeletonBlock v-for="i in 4" :key="i" :rows="1" />
        </div>
        <EmptyState
          v-else-if="shops.length === 0"
          title="没有符合条件的商家"
          description="试着放宽筛选条件"
          button-text="清空筛选"
          icon="🔍"
          @action="resetFilters"
        />
        <template v-else>
          <div class="grid gap-4 md:grid-cols-2">
            <ShopCard v-for="shop in shops" :key="shop.id" :shop="shop" />
          </div>
          <div class="mt-6 flex justify-end">
            <el-pagination
              v-model:current-page="pageNum"
              :page-size="pageSize"
              :total="total"
              layout="prev, pager, next"
              @current-change="load"
            />
          </div>
        </template>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ShopCard from '@/components/ShopCard.vue'
import SkeletonBlock from '@/components/SkeletonBlock.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getCategories, getShops } from '@/api/catalog'
import type { Category, Shop } from '@/types'

const route = useRoute()
const router = useRouter()

const categories = ref<Category[]>([])
const shops = ref<Shop[]>([])
const loading = ref(true)
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(6)
const keyword = ref(String(route.query.keyword ?? ''))
const categoryId = ref(Number(route.query.categoryId ?? 10))
const hasPromotion = ref(false)
const minRating = ref(0)
const maxDeliveryFeeFen = ref(99999)

function pickCategory(id: number): void {
  categoryId.value = id
  pageNum.value = 1
  void load()
}

function resetFilters(): void {
  categoryId.value = 10
  hasPromotion.value = false
  minRating.value = 0
  maxDeliveryFeeFen.value = 99999
  pageNum.value = 1
  void load()
}

async function load(): Promise<void> {
  loading.value = true
  try {
    const result = await getShops({
      keyword: keyword.value,
      categoryId: categoryId.value,
      hasPromotion: hasPromotion.value || undefined,
      minRating: minRating.value || undefined,
      maxDeliveryFeeFen:
        maxDeliveryFeeFen.value === 99999 ? undefined : maxDeliveryFeeFen.value,
      pageNum: pageNum.value,
      pageSize: pageSize.value,
    })
    shops.value = result.list
    total.value = result.total
    void router.replace({
      name: 'category',
      query: {
        ...(keyword.value ? { keyword: keyword.value } : {}),
        ...(categoryId.value !== 10 ? { categoryId: String(categoryId.value) } : {}),
      },
    })
  } finally {
    loading.value = false
  }
}

watch(
  () => route.query.keyword,
  (value) => {
    keyword.value = String(value ?? '')
    void load()
  },
)

onMounted(async () => {
  categories.value = await getCategories()
  await load()
})
</script>
