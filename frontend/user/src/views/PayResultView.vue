<template>
  <div class="mx-auto w-full max-w-[1200px] px-4 py-6">
    <div class="grid gap-4 lg:grid-cols-[1fr_320px]">
      <section class="rounded-xl bg-white p-8 text-center">
        <div v-if="status === 'PROCESSING'" class="text-warning">
          <p class="text-4xl">⏳</p>
          <p class="mt-3 text-lg font-semibold">支付处理中</p>
          <p class="mt-1 text-sm text-gray-500">{{ message }}</p>
          <el-button class="mt-5" type="primary" @click="queryResult">查询结果</el-button>
        </div>

        <div v-else-if="status === 'SUCCESS'" class="text-success">
          <p class="text-4xl">✅</p>
          <p class="mt-3 text-lg font-semibold">支付成功</p>
          <p class="mt-1 text-sm text-gray-500">
            订单号 {{ orderNo }} · 实付 {{ formatYuan(payAmountFen) }}
          </p>
          <div class="mt-5 flex justify-center gap-3">
            <el-button type="primary" @click="goOrders">查看订单</el-button>
            <el-button @click="goHome">返回首页</el-button>
          </div>
        </div>

        <div v-else class="text-danger">
          <p class="text-4xl">❌</p>
          <p class="mt-3 text-lg font-semibold">支付失败</p>
          <p class="mt-1 text-sm text-gray-500">{{ message || '支付未完成，请重新发起支付' }}</p>
          <div class="mt-5 flex justify-center gap-3">
            <el-button type="primary" @click="repay">重新支付</el-button>
            <el-button @click="goCart">返回购物车</el-button>
          </div>
        </div>
      </section>

      <aside class="rounded-xl bg-white p-4">
        <p class="mb-3 text-sm font-semibold text-gray-800">温馨提示与帮助</p>
        <p class="text-xs text-gray-600">
          · 支付成功后商家将在 5 分钟内接单，可在「我的订单」查看配送进度。
        </p>
        <p class="mt-2 text-xs text-gray-600">
          · 如遇餐品问题，可在订单详情申请退款，客服将在 15 分钟内响应。
        </p>
        <p class="mt-2 text-xs text-gray-600">· 支付失败不会产生扣款，请重新发起支付或更换支付方式。</p>
        <div class="my-3 border-t border-dashed border-gray-200" />
        <p class="text-xs text-gray-500">需要更多帮助？</p>
        <el-button class="mt-2 w-full" size="small" @click="goOrders">我的订单</el-button>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import { getOrder, payOrder } from '@/api/order'
import type { PayResultStatus } from '@/types'
import { formatYuan } from '@/utils/money'

const route = useRoute()
const router = useRouter()

const orderNo = String(route.params.orderNo ?? '')
const status = ref<PayResultStatus>('PROCESSING')
const message = ref('')
const payAmountFen = ref(0)

/** mock=success|failed|processing 用于原型状态下演示三态，不传则真实请求支付接口 */
async function run(): Promise<void> {
  const mock = String(route.query.mock ?? '')
  const result = await payOrder(orderNo, mock || undefined)
  status.value = result.status
  message.value = result.message
  payAmountFen.value = (await getOrder(orderNo)).payAmountFen
}

function queryResult(): void {
  void run()
}

function repay(): void {
  void run()
}

function goOrders(): void {
  void router.push({ name: 'orders' })
}

function goHome(): void {
  void router.push({ name: 'home' })
}

function goCart(): void {
  void router.push({ name: 'cart' })
}

onMounted(async () => {
  try {
    payAmountFen.value = (await getOrder(orderNo)).payAmountFen
  } catch {
    ElMessage.error('订单不存在')
  }
  await run()
})
</script>
