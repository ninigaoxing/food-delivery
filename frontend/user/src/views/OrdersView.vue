<template>
  <div class="mx-auto w-full max-w-[1200px] px-4 py-6">
    <div class="mb-4 flex items-center justify-between rounded-xl bg-white p-4">
      <div>
        <h1 class="text-lg font-semibold text-gray-900">我的订单</h1>
        <p class="mt-1 text-sm text-gray-500">近 30 天订单</p>
      </div>
    </div>

    <div class="mb-4 rounded-xl bg-white p-2">
      <el-radio-group v-model="tab" size="small" @change="load">
        <el-radio-button value="ALL">全部</el-radio-button>
        <el-radio-button value="ONGOING">进行中</el-radio-button>
        <el-radio-button value="COMPLETED">已完成</el-radio-button>
        <el-radio-button value="CANCELED">已取消</el-radio-button>
      </el-radio-group>
    </div>

    <div v-if="loading" class="space-y-4">
      <SkeletonBlock v-for="i in 3" :key="i" :rows="1" />
    </div>

    <EmptyState
      v-else-if="orders.length === 0"
      title="暂无订单"
      description="还没有下过单，先去挑几样喜欢的吧"
      button-text="去点餐"
      icon="📦"
      @action="goHome"
    />

    <template v-else>
      <div class="space-y-4">
        <article v-for="order in orders" :key="order.orderNo" class="rounded-xl bg-white p-4">
          <div class="flex items-center justify-between">
            <div class="flex items-center gap-2">
              <ThumbImage :src="order.logoUrl" :name="order.shopName" class="h-8 w-8 shrink-0" />
              <span class="font-medium text-gray-900">{{ order.shopName }}</span>
            </div>
            <StatusTag :status="order.status" />
          </div>

          <div class="mt-3 flex gap-2 overflow-x-auto">
            <ThumbImage
              v-for="item in order.items"
              :key="item.dishId"
              :src="item.imageUrl"
              :name="item.dishName"
              class="h-14 w-14 shrink-0"
            />
          </div>

          <div class="mt-3 flex items-center justify-between text-sm">
            <span class="text-gray-500">{{ order.createTime }}</span>
            <span>
              共 {{ totalQuantity(order) }} 件 · 实付
              <span class="text-accent">{{ formatYuan(order.payAmountFen) }}</span>
            </span>
          </div>

          <div
            v-if="['PENDING_ACCEPT', 'ACCEPTED', 'DELIVERING'].includes(order.status)"
            class="mt-3 rounded-lg bg-brand-light px-3 py-2 text-xs text-gray-700"
          >
            {{ order.statusText }}
            <span v-if="order.rider">· 骑手 {{ order.rider.name }} 已接单</span>
            <span v-else>· 商家备餐中，骑手待分配</span>
          </div>

          <div class="my-3 border-t border-dashed border-gray-200" />

          <div class="flex flex-wrap justify-end gap-2">
            <el-button size="small" @click="goDetail(order.orderNo)">订单详情</el-button>
            <el-button
              v-if="order.actions.includes('pay')"
              size="small"
              type="primary"
              @click="pay(order.orderNo)"
            >
              去支付
            </el-button>
            <el-button
              v-if="order.actions.includes('confirm')"
              size="small"
              type="primary"
              @click="confirmReceive(order.orderNo)"
            >
              确认收货
            </el-button>
            <el-button
              v-if="order.actions.includes('cancel')"
              size="small"
              @click="cancel(order.orderNo)"
            >
              取消订单
            </el-button>
            <el-button
              v-if="order.actions.includes('reorder')"
              size="small"
              type="primary"
              @click="reorder(order)"
            >
              再次购买
            </el-button>
            <el-button
              v-if="order.actions.includes('review')"
              size="small"
              @click="review"
            >
              评价
            </el-button>
            <el-button
              v-if="order.actions.includes('delete')"
              size="small"
              @click="remove(order.orderNo)"
            >
              删除订单
            </el-button>
          </div>
        </article>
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
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import 'element-plus/theme-chalk/el-message-box.css'
import ThumbImage from '@/components/ThumbImage.vue'
import StatusTag from '@/components/StatusTag.vue'
import SkeletonBlock from '@/components/SkeletonBlock.vue'
import EmptyState from '@/components/EmptyState.vue'
import { cancelOrder, confirmOrder, deleteOrder, getOrders } from '@/api/order'
import type { Order, OrderTabKey } from '@/types'
import { formatYuan } from '@/utils/money'

const router = useRouter()

const tab = ref<OrderTabKey>('ALL')
const orders = ref<Order[]>([])
const loading = ref(true)
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(5)

function totalQuantity(order: Order): number {
  return order.items.reduce((sum, item) => sum + item.quantity, 0)
}

async function load(): Promise<void> {
  loading.value = true
  pageNum.value = 1
  try {
    const result = await getOrders({ status: tab.value, pageNum: pageNum.value, pageSize: pageSize.value })
    orders.value = result.list
    total.value = result.total
  } finally {
    loading.value = false
  }
}

function goDetail(orderNo: string): void {
  void router.push({ name: 'order-detail', params: { orderNo } })
}

function goHome(): void {
  void router.push({ name: 'home' })
}

function pay(orderNo: string): void {
  void router.push({ name: 'pay-result', params: { orderNo } })
}

async function cancel(orderNo: string): Promise<void> {
  try {
    await ElMessageBox.confirm('确定要取消该订单吗？', '提示', {
      confirmButtonText: '取消订单',
      cancelButtonText: '再想想',
    })
  } catch {
    return
  }
  try {
    await cancelOrder(orderNo)
    ElMessage.success('订单已取消')
    await load()
  } catch (error) {
    ElMessage.error((error as Error).message)
  }
}

async function confirmReceive(orderNo: string): Promise<void> {
  await confirmOrder(orderNo)
  ElMessage.success('已确认收货')
  await load()
}

async function remove(orderNo: string): Promise<void> {
  try {
    await ElMessageBox.confirm('删除后不可恢复，确定删除该订单吗？', '提示', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  await deleteOrder(orderNo)
  ElMessage.success('订单已删除')
  await load()
}

async function reorder(order: Order): Promise<void> {
  await router.push({ name: 'shop', params: { id: order.shopId } })
}

function review(): void {
  ElMessage.info('评价功能敬请期待')
}

onMounted(load)
</script>
