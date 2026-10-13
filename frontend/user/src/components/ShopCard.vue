<template>
  <div
    class="cursor-pointer rounded-xl bg-white p-4 shadow-sm transition hover:shadow-md"
    @click="go"
  >
    <div class="flex gap-3">
      <ThumbImage :src="shop.logoUrl" :name="shop.name" class="h-16 w-16 shrink-0" />
      <div class="min-w-0 flex-1">
        <p class="truncate font-medium text-gray-900">{{ shop.name }}</p>
        <p class="mt-1 text-xs text-gray-500">
          评分 {{ shop.rating }} · 月售 {{ shop.monthlySales }} ·
          {{ formatDistance(shop.distanceMeter) }}
        </p>
        <p class="mt-1 text-xs text-gray-500">
          {{ formatYuan(shop.minOrderAmountFen) }} 起送 · 配送
          {{ formatYuan(shop.deliveryFeeFen) }} · {{ shop.deliveryMinutes }} 分钟
        </p>
      </div>
    </div>
    <div class="mt-3 flex flex-wrap gap-1">
      <el-tag
        v-for="promotion in shop.promotions"
        :key="promotion"
        size="small"
        type="danger"
        effect="plain"
      >
        {{ promotion }}
      </el-tag>
      <el-tag v-if="shop.status === 'CLOSED'" size="small" type="info">已打烊</el-tag>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import ThumbImage from '@/components/ThumbImage.vue'
import type { Shop } from '@/types'
import { formatDistance } from '@/utils/format'
import { formatYuan } from '@/utils/money'

const props = defineProps<{ shop: Shop }>()
const router = useRouter()

function go(): void {
  void router.push({ name: 'shop', params: { id: props.shop.id } })
}
</script>
