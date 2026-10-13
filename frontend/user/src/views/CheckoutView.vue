<template>
  <div class="mx-auto w-full max-w-[1200px] px-4 py-6">
    <div class="mb-4 flex items-center justify-between rounded-xl bg-white p-4">
      <div>
        <h1 class="text-lg font-semibold text-gray-900">确认订单</h1>
        <p class="mt-1 text-sm text-gray-500">请核对收货信息与商品，确认无误后提交支付</p>
      </div>
      <RouterLink to="/cart" class="text-sm text-brand">返回购物车</RouterLink>
    </div>

    <div v-if="loading" class="space-y-4">
      <SkeletonBlock :rows="2" />
      <SkeletonBlock :rows="3" />
    </div>

    <div v-else class="grid gap-4 lg:grid-cols-[1fr_320px]">
      <div class="space-y-4">
        <!-- 收货地址 -->
        <section class="rounded-xl bg-white p-4">
          <div class="mb-3 flex items-center justify-between">
            <p class="font-semibold text-gray-900">收货地址</p>
            <el-button link type="primary" @click="openAddressDialog">新增地址</el-button>
          </div>
          <el-alert
            v-if="addressStore.list.length === 0"
            type="warning"
            show-icon
            :closable="false"
            title="还没有收货地址，请先新增一个收货地址"
          />
          <el-radio-group v-else v-model="addressId" class="grid gap-2 md:grid-cols-2">
            <el-radio
              v-for="address in addressStore.list"
              :key="address.id"
              :value="address.id"
              class="w-full"
            >
              <span class="text-sm">{{ address.building }} · {{ address.detail }}</span>
              <span class="ml-2 text-xs text-gray-500">
                {{ address.receiver }} {{ maskPhone(address.phone) }}
              </span>
              <el-tag v-if="address.isDefault" size="small" class="ml-2">默认</el-tag>
            </el-radio>
          </el-radio-group>
        </section>

        <!-- 配送时间 -->
        <section class="rounded-xl bg-white p-4">
          <p class="mb-3 font-semibold text-gray-900">配送时间</p>
          <el-radio-group v-model="deliveryTime">
            <el-radio value="立即配送">立即配送</el-radio>
            <el-radio value="11:30-12:00">11:30-12:00</el-radio>
            <el-radio value="12:00-12:30">12:00-12:30</el-radio>
            <el-radio value="17:30-18:00">17:30-18:00</el-radio>
          </el-radio-group>
        </section>

        <!-- 订单商品 -->
        <section class="rounded-xl bg-white p-4">
          <p class="mb-3 font-semibold text-gray-900">订单商品</p>
          <div
            v-for="item in cartStore.items"
            :key="item.dishId"
            class="flex items-center justify-between border-b border-gray-100 py-2 last:border-0"
          >
            <div class="flex items-center gap-3">
              <ThumbImage :src="item.imageUrl" :name="item.dishName" class="h-10 w-10 shrink-0" />
              <span class="text-sm">{{ item.dishName }}</span>
            </div>
            <div class="text-sm text-gray-600">
              {{ formatYuan(item.priceFen) }} × {{ item.quantity }}
              <span class="ml-2 text-gray-900">
                {{ formatYuan(item.priceFen * item.quantity) }}
              </span>
            </div>
          </div>
        </section>

        <!-- 优惠信息 -->
        <section class="rounded-xl bg-white p-4">
          <p class="mb-3 font-semibold text-gray-900">优惠信息</p>
          <el-radio-group v-model="couponId" class="grid gap-2">
            <el-radio :value="0">不使用优惠券</el-radio>
            <el-radio
              v-for="coupon in coupons"
              :key="coupon.id"
              :value="coupon.id"
              :disabled="!coupon.available"
            >
              {{ coupon.name }}
              <span class="ml-2 text-xs text-gray-500">
                满 {{ formatYuan(coupon.thresholdFen) }} 减
                {{ formatYuan(coupon.discountFen) }}
                <template v-if="!coupon.available">
                  （还差 {{ formatYuan(coupon.gapFen) }}）
                </template>
              </span>
            </el-radio>
          </el-radio-group>
        </section>

        <!-- 订单备注 -->
        <section class="rounded-xl bg-white p-4">
          <p class="mb-3 font-semibold text-gray-900">订单备注</p>
          <el-input
            v-model="remark"
            type="textarea"
            maxlength="50"
            show-word-limit
            :rows="2"
            placeholder="口味、餐具数量等，50 字以内"
          />
        </section>

        <!-- 支付方式 -->
        <section class="rounded-xl bg-white p-4">
          <p class="mb-3 font-semibold text-gray-900">支付方式</p>
          <el-radio-group v-model="payMethod">
            <el-radio value="微信支付">微信支付</el-radio>
            <el-radio value="支付宝">支付宝</el-radio>
            <el-radio value="校园卡">校园卡</el-radio>
          </el-radio-group>
        </section>
      </div>

      <aside class="space-y-4">
        <section class="rounded-xl bg-white p-4">
          <p class="mb-3 font-semibold text-gray-900">订单摘要</p>
          <p class="flex justify-between text-sm">
            <span class="text-gray-500">商品小计</span>
            <span>{{ formatYuan(cartStore.goodsAmountFen) }}</span>
          </p>
          <p class="mt-2 flex justify-between text-sm">
            <span class="text-gray-500">配送费</span>
            <span>{{ formatYuan(cartStore.cart.deliveryFeeFen) }}</span>
          </p>
          <p class="mt-2 flex justify-between text-sm">
            <span class="text-gray-500">优惠减免</span>
            <span class="text-accent">-{{ formatYuan(discountFen) }}</span>
          </p>
          <div class="my-3 border-t border-dashed border-gray-200" />
          <p class="flex justify-between">
            <span class="text-gray-500">实付</span>
            <span class="text-lg text-accent">{{ formatYuan(payAmountFen) }}</span>
          </p>
          <el-button
            class="mt-4 w-full"
            type="primary"
            :loading="submitting"
            :disabled="!canSubmit"
            @click="submit"
          >
            提交订单
          </el-button>
          <p v-if="!addressId" class="mt-2 text-xs text-gray-400">请先选择收货地址</p>
          <p v-else-if="!cartStore.meetsMinOrder" class="mt-2 text-xs text-gray-400">
            还差 {{ formatYuan(cartStore.gapToMinOrderFen) }} 起送
          </p>
        </section>

        <section class="rounded-xl bg-white p-4 text-xs text-gray-600">
          <p class="mb-2 text-sm font-semibold text-gray-800">送达信息</p>
          <p>{{ deliveryTime === '立即配送' ? '预计 30 分钟内送达' : deliveryTime + ' 送达' }}</p>
          <p class="mt-1">{{ selectedAddressText }}</p>
        </section>

        <section class="rounded-xl bg-white p-4 text-xs text-gray-600">
          <p class="mb-2 text-sm font-semibold text-gray-800">服务保障</p>
          <p>· 超时赔付 · 食品安全 · 极速退款</p>
        </section>

        <section class="rounded-xl bg-white p-4 text-xs text-gray-600">
          <p class="mb-2 text-sm font-semibold text-gray-800">商家信息</p>
          <p>{{ cartStore.cart.shopName }}</p>
        </section>

        <section class="rounded-xl bg-white p-4 text-xs text-gray-600">
          <p class="mb-2 text-sm font-semibold text-gray-800">发票信息</p>
          <p>本单暂不支持开票，如需发票请联系商家</p>
        </section>
      </aside>
    </div>

    <AddressDialog
      v-model="dialogVisible"
      :address="null"
      :submitting="savingAddress"
      @submit="saveAddress"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import ThumbImage from '@/components/ThumbImage.vue'
import SkeletonBlock from '@/components/SkeletonBlock.vue'
import AddressDialog from '@/components/AddressDialog.vue'
import { getAvailableCoupons } from '@/api/promotion'
import { previewOrder, submitOrder } from '@/api/order'
import { useCartStore } from '@/stores/cart'
import { useAddressStore } from '@/stores/address'
import type { AddressPayload, Coupon } from '@/types'
import { maskPhone } from '@/utils/format'
import { calcPayAmount, formatYuan } from '@/utils/money'
import { canSubmitOrder, validateRemark } from '@/utils/order'
import { BusinessError } from '@/utils/request'

const router = useRouter()
const cartStore = useCartStore()
const addressStore = useAddressStore()

const loading = ref(true)
const submitting = ref(false)
const savingAddress = ref(false)
const dialogVisible = ref(false)
const coupons = ref<Coupon[]>([])
const addressId = ref(0)
const couponId = ref(0)
const deliveryTime = ref('立即配送')
const payMethod = ref('微信支付')
const remark = ref('')
const preview = ref({ deliverable: true, belowMinAmountFen: 0 })

const discountFen = computed(() => {
  const coupon = coupons.value.find((item) => item.id === couponId.value)
  if (!coupon || !coupon.available) return 0
  return coupon.discountFen
})

const payAmountFen = computed(() =>
  calcPayAmount(cartStore.goodsAmountFen, cartStore.cart.deliveryFeeFen, discountFen.value),
)

const canSubmit = computed(() =>
  canSubmitOrder({
    addressId: addressId.value,
    meetsMinOrder: cartStore.meetsMinOrder,
    itemCount: cartStore.items.length,
    unavailableCount: cartStore.unavailableItems.length,
    submitting: submitting.value,
  }),
)

const selectedAddressText = computed(() => {
  const address = addressStore.list.find((item) => item.id === addressId.value)
  return address ? `${address.building} ${address.detail}` : '请选择收货地址'
})

function openAddressDialog(): void {
  dialogVisible.value = true
}

async function saveAddress(payload: AddressPayload): Promise<void> {
  savingAddress.value = true
  try {
    const saved = await addressStore.save(null, payload)
    addressId.value = saved.id
    dialogVisible.value = false
    ElMessage.success('地址已保存')
  } finally {
    savingAddress.value = false
  }
}

async function loadPreview(): Promise<void> {
  if (!addressId.value) return
  preview.value = await previewOrder({
    shopId: cartStore.cart.shopId,
    addressId: addressId.value,
    couponId: couponId.value || null,
    items: cartStore.items.map((item) => ({ dishId: item.dishId, quantity: item.quantity })),
  })
}

async function submit(): Promise<void> {
  if (!canSubmit.value) return
  if (!validateRemark(remark.value)) {
    ElMessage.warning('备注请控制在 50 字以内')
    return
  }
  submitting.value = true
  try {
    const { orderNo } = await submitOrder({
      shopId: cartStore.cart.shopId,
      addressId: addressId.value,
      couponId: couponId.value || null,
      payMethod: payMethod.value,
      remark: remark.value,
      expectDeliveryTime: deliveryTime.value,
      items: cartStore.items.map((item) => ({ dishId: item.dishId, quantity: item.quantity })),
    })
    await cartStore.refresh()
    void router.push({ name: 'pay-result', params: { orderNo } })
  } catch (error) {
    if (error instanceof BusinessError) {
      ElMessage.error(error.message)
    }
  } finally {
    submitting.value = false
  }
}

watch([addressId, couponId, () => cartStore.goodsAmountFen], () => {
  void loadPreview()
})

onMounted(async () => {
  await cartStore.refresh()
  await addressStore.load()
  const defaultAddress = addressStore.defaultAddress
  if (defaultAddress) addressId.value = defaultAddress.id
  coupons.value = await getAvailableCoupons({
    shopId: cartStore.cart.shopId,
    amountFen: cartStore.goodsAmountFen,
  })
  loading.value = false
  await loadPreview()
})
</script>
