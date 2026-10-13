<template>
  <div class="mx-auto w-full max-w-[1200px] px-4 py-6">
    <div class="mb-4 flex items-center justify-between rounded-xl bg-white p-4">
      <h1 class="text-lg font-semibold text-gray-900">订单详情</h1>
      <RouterLink to="/orders" class="text-sm text-brand">返回订单列表</RouterLink>
    </div>

    <SkeletonBlock v-if="loading" :rows="3" />

    <div v-else-if="order" class="space-y-4">
      <!-- 状态卡片 -->
      <section class="rounded-xl bg-white p-4">
        <div class="flex flex-wrap items-center justify-between">
          <div>
            <p class="text-lg font-semibold text-gray-900">{{ order.statusText }}</p>
            <p class="mt-1 text-sm text-gray-500">
              预计 {{ formatDateTime(order.expectDeliveryTime) }} 前送达
            </p>
          </div>
          <div class="text-sm text-gray-600">
            <p>配送方式：骑手配送</p>
            <p class="mt-1">订单号 {{ order.orderNo }}</p>
          </div>
        </div>
      </section>

      <!-- 时间轴 -->
      <section class="rounded-xl bg-white p-4">
        <p class="mb-3 font-semibold text-gray-900">配送进度</p>
        <el-timeline>
          <el-timeline-item
            v-for="(node, index) in order.timeline"
            :key="node.status"
            :type="node.current ? 'primary' : index < currentIndex ? 'success' : 'info'"
            :hollow="!node.time"
          >
            <p :class="node.current ? 'font-medium text-brand' : 'text-gray-700'">
              {{ node.title }}
            </p>
            <p class="text-xs text-gray-400">{{ formatDateTime(node.time) }}</p>
          </el-timeline-item>
        </el-timeline>
      </section>

      <!-- 骑手 -->
      <section class="rounded-xl bg-white p-4">
        <div class="flex items-center justify-between">
          <div class="flex items-center gap-3">
            <ThumbImage
              :src="order.rider?.avatarUrl"
              :name="order.rider?.name ?? '待'"
              class="h-10 w-10 shrink-0"
            />
            <div v-if="order.rider">
              <p class="text-sm font-medium">{{ order.rider.name }}</p>
              <p class="text-xs text-gray-500">{{ maskPhone(order.rider.phone) }}</p>
            </div>
            <p v-else class="text-sm text-gray-500">商家备餐中，骑手待分配</p>
          </div>
          <el-button
            v-if="order.actions.includes('contactRider') && order.rider"
            size="small"
            @click="contactRider"
          >
            联系骑手
          </el-button>
        </div>
      </section>

      <!-- 商品与金额 -->
      <section class="rounded-xl bg-white p-4">
        <p class="mb-3 font-semibold text-gray-900">订单信息</p>
        <div
          v-for="item in order.items"
          :key="item.dishId"
          class="flex items-center justify-between border-b border-gray-100 py-2 last:border-0"
        >
          <div class="flex items-center gap-3">
            <ThumbImage :src="item.imageUrl" :name="item.dishName" class="h-10 w-10 shrink-0" />
            <span class="text-sm">{{ item.dishName }}</span>
          </div>
          <span class="text-sm text-gray-600">
            {{ formatYuan(item.priceFen) }} × {{ item.quantity }}
          </span>
        </div>

        <div class="mt-3 space-y-2 text-sm">
          <p class="flex justify-between">
            <span class="text-gray-500">商品小计</span>
            <span>{{ formatYuan(order.goodsAmountFen) }}</span>
          </p>
          <p class="flex justify-between">
            <span class="text-gray-500">配送费</span>
            <span>{{ formatYuan(order.deliveryFeeFen) }}</span>
          </p>
          <p class="flex justify-between">
            <span class="text-gray-500">优惠</span>
            <span class="text-accent">-{{ formatYuan(order.discountFen) }}</span>
          </p>
          <p class="flex justify-between">
            <span class="text-gray-500">实付</span>
            <span class="text-lg text-accent">{{ formatYuan(order.payAmountFen) }}</span>
          </p>
        </div>

        <div class="mt-4 space-y-2 border-t border-dashed border-gray-200 pt-3 text-xs text-gray-500">
          <p>支付方式：{{ order.payMethod }}</p>
          <p>订单号：{{ order.orderNo }}</p>
          <p>下单时间：{{ formatDateTime(order.createTime) }}</p>
          <p>收货地址：{{ order.address.building }} {{ order.address.detail }}</p>
          <p v-if="order.remark">备注：{{ order.remark }}</p>
        </div>
      </section>

      <!-- 底部操作 -->
      <section class="rounded-xl bg-white p-4">
        <p class="mb-3 text-xs text-gray-500">
          预计 {{ formatDateTime(order.expectDeliveryTime) }} 前送达，送达后可确认收货；如需帮助可联系骑手或申请售后
        </p>
        <div class="flex flex-wrap gap-2">
          <el-button
            v-if="order.actions.includes('confirm')"
            type="primary"
            size="small"
            @click="confirmReceive"
          >
            确认收货
          </el-button>
          <el-button
            v-if="order.actions.includes('cancel')"
            size="small"
            @click="cancel"
          >
            取消订单
          </el-button>
          <el-button
            v-if="order.actions.includes('afterSale')"
            size="small"
            @click="afterSale"
          >
            申请售后
          </el-button>
          <el-button v-if="order.actions.includes('reorder')" size="small" @click="reorder">
            再次购买
          </el-button>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import ThumbImage from '@/components/ThumbImage.vue'
import SkeletonBlock from '@/components/SkeletonBlock.vue'
import { confirmOrder, getOrder } from '@/api/order'
import type { Order } from '@/types'
import { formatDateTime, maskPhone } from '@/utils/format'
import { formatYuan } from '@/utils/money'

const route = useRoute()
const router = useRouter()

const orderNo = String(route.params.orderNo ?? '')
const order = ref<Order | null>(null)
const loading = ref(true)

const currentIndex = computed(() =>
  order.value ? order.value.timeline.findIndex((node) => node.current) : 0,
)

async function confirmReceive(): Promise<void> {
  order.value = await confirmOrder(orderNo)
  ElMessage.success('已确认收货')
}

async function cancel(): Promise<void> {
  void router.push({ name: 'orders' })
}

function afterSale(): void {
  ElMessage.info('售后申请已提交，客服将在 15 分钟内响应')
}

function contactRider(): void {
  ElMessage.info('正在呼叫骑手…')
}

function reorder(): void {
  if (order.value) void router.push({ name: 'shop', params: { id: order.value.shopId } })
}

onMounted(async () => {
  try {
    order.value = await getOrder(orderNo)
  } finally {
    loading.value = false
  }
})
</script>
