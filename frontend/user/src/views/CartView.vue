<template>
  <div class="mx-auto w-full max-w-[1200px] px-4 py-6">
    <div class="mb-4 flex items-center justify-between rounded-xl bg-white p-4">
      <div>
        <h1 class="text-lg font-semibold text-gray-900">购物车</h1>
        <p class="mt-1 text-sm text-gray-500">
          共 {{ cartStore.totalQuantity }} 件商品 · 来自 {{ shopCount }} 家店铺
        </p>
      </div>
      <RouterLink to="/category" class="text-sm text-brand">继续挑商品</RouterLink>
    </div>

    <EmptyState
      v-if="cartStore.isEmpty"
      title="购物车还是空的"
      description="快去挑几样喜欢的吧，校园好店 30 分钟送达"
      button-text="去逛逛"
      icon="🛒"
      @action="goShopping"
    />

    <div v-else class="grid gap-4 lg:grid-cols-[1fr_300px]">
      <div class="space-y-4">
        <el-alert
          v-if="cartStore.unavailableItems.length > 0"
          type="warning"
          show-icon
          :closable="false"
          title="部分菜品已下架或价格变动，请移除后再结算"
        />

        <div class="rounded-xl bg-white p-4">
          <el-table :data="cartStore.items" style="width: 100%">
            <el-table-column label="商品" min-width="220">
              <template #default="{ row }">
                <div class="flex items-center gap-3">
                  <ThumbImage :src="row.imageUrl" :name="row.dishName" class="h-12 w-12 shrink-0" />
                  <div class="min-w-0">
                    <p class="truncate text-sm">{{ row.dishName }}</p>
                    <p class="text-xs text-gray-400">{{ row.specText }}</p>
                    <el-tag v-if="!row.available" size="small" type="danger">已失效</el-tag>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="单价" width="100">
              <template #default="{ row }">{{ formatYuan(row.priceFen) }}</template>
            </el-table-column>
            <el-table-column label="数量" width="140">
              <template #default="{ row }">
                <DishStepper
                  :quantity="row.quantity"
                  @change="(quantity: number) => changeQuantity(row.dishId, quantity)"
                />
              </template>
            </el-table-column>
            <el-table-column label="小计" width="100">
              <template #default="{ row }">
                {{ formatYuan(row.priceFen * row.quantity) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80">
              <template #default="{ row }">
                <el-button link type="danger" @click="removeItem(row.dishId)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="rounded-xl bg-white p-4">
          <p class="mb-3 font-semibold text-gray-900">结算汇总</p>
          <p class="flex justify-between text-sm">
            <span class="text-gray-500">商品小计</span>
            <span>{{ formatYuan(cartStore.goodsAmountFen) }}</span>
          </p>
          <p class="mt-2 flex justify-between text-sm">
            <span class="text-gray-500">配送费</span>
            <span>{{ formatYuan(cartStore.cart.deliveryFeeFen) }}</span>
          </p>
          <div class="my-3 border-t border-dashed border-gray-200" />
          <p class="flex justify-between">
            <span class="text-gray-500">合计</span>
            <span class="text-lg text-accent">{{ formatYuan(totalAmountFen) }}</span>
          </p>
          <el-button
            class="mt-4 w-full"
            type="primary"
            :disabled="!cartStore.meetsMinOrder || cartStore.unavailableItems.length > 0"
            @click="goCheckout"
          >
            <span v-if="cartStore.meetsMinOrder">去结算</span>
            <span v-else>还差 {{ formatYuan(cartStore.gapToMinOrderFen) }} 起送</span>
          </el-button>
        </div>
      </div>

      <aside class="space-y-4">
        <div class="rounded-xl bg-white p-4">
          <p class="mb-3 text-sm font-semibold">猜你喜欢</p>
          <div class="space-y-3">
            <div
              v-for="shop in recommends"
              :key="shop.id"
              class="cursor-pointer text-sm hover:text-brand"
              @click="goShop(shop.id)"
            >
              {{ shop.name }}
            </div>
          </div>
        </div>

        <div class="rounded-xl bg-white p-4">
          <p class="mb-3 text-sm font-semibold">可用优惠券</p>
          <div
            v-for="coupon in coupons"
            :key="coupon.id"
            class="mb-2 rounded-lg border border-dashed p-2 text-xs"
            :class="coupon.available ? 'border-accent text-gray-700' : 'border-gray-200 text-gray-400'"
          >
            <p class="font-medium">{{ coupon.name }}</p>
            <p v-if="coupon.available" class="mt-1 text-accent">
              满 {{ formatYuan(coupon.thresholdFen) }} 减 {{ formatYuan(coupon.discountFen) }}
            </p>
            <p v-else class="mt-1">还差 {{ formatYuan(coupon.gapFen) }} 可用</p>
          </div>
        </div>

        <div class="rounded-xl bg-white p-4 text-xs text-gray-600">
          <p class="mb-2 text-sm font-semibold text-gray-800">配送信息</p>
          <p>预计 30 分钟内送达</p>
          <p class="mt-1">起送 {{ formatYuan(cartStore.cart.minOrderAmountFen) }}</p>
          <p class="mt-1">配送费 {{ formatYuan(cartStore.cart.deliveryFeeFen) }}</p>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import 'element-plus/theme-chalk/el-message-box.css'
import ThumbImage from '@/components/ThumbImage.vue'
import DishStepper from '@/components/DishStepper.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getShops } from '@/api/catalog'
import { getAvailableCoupons } from '@/api/promotion'
import { useCartStore } from '@/stores/cart'
import type { Coupon, Shop } from '@/types'
import { formatYuan } from '@/utils/money'

const router = useRouter()
const cartStore = useCartStore()

const coupons = ref<Coupon[]>([])
const recommends = ref<Shop[]>([])

const shopCount = computed(() => (cartStore.cart.shopId ? 1 : 0))
const totalAmountFen = computed(
  () => cartStore.goodsAmountFen + cartStore.cart.deliveryFeeFen,
)

async function changeQuantity(dishId: number, quantity: number): Promise<void> {
  const result = await cartStore.setQuantity(dishId, quantity)
  if (!result.ok) ElMessage.error(result.message ?? '操作失败')
}

async function removeItem(dishId: number): Promise<void> {
  try {
    await ElMessageBox.confirm('确定要删除该商品吗？', '提示', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  await cartStore.remove(dishId)
}

function goCheckout(): void {
  void router.push({ name: 'checkout' })
}

function goShopping(): void {
  void router.push({ name: 'category' })
}

function goShop(shopId: number): void {
  void router.push({ name: 'shop', params: { id: shopId } })
}

async function loadCoupons(): Promise<void> {
  coupons.value = await getAvailableCoupons({
    shopId: cartStore.cart.shopId,
    amountFen: cartStore.goodsAmountFen,
  })
}

watch(() => cartStore.goodsAmountFen, loadCoupons)

onMounted(async () => {
  await cartStore.refresh()
  await loadCoupons()
  const result = await getShops({ pageSize: 3, sort: 'sales' })
  recommends.value = result.list
})
</script>
