<template>
  <div class="mx-auto w-full max-w-[1200px] px-4 py-6">
    <div v-if="loading" class="space-y-4">
      <SkeletonBlock :rows="2" />
      <SkeletonBlock :rows="4" />
    </div>

    <template v-else>
      <!-- 商家头部 -->
      <section class="rounded-xl bg-white p-6">
        <div class="flex gap-4">
          <ThumbImage :src="shop.logoUrl" :name="shop.name" class="h-20 w-20 shrink-0" />
          <div class="min-w-0 flex-1">
            <div class="flex flex-wrap items-center gap-3">
              <h1 class="text-xl font-semibold text-gray-900">{{ shop.name }}</h1>
              <el-button size="small" :type="favorite ? 'primary' : 'default'" @click="toggleFavorite">
                {{ favorite ? '已收藏' : '收藏' }}
              </el-button>
              <el-button size="small" @click="share">分享</el-button>
            </div>
            <p class="mt-2 text-sm text-gray-600">
              评分 {{ shop.rating }} · 月售 {{ shop.monthlySales }} ·
              {{ formatDistance(shop.distanceMeter) }} · {{ shop.deliveryMinutes }} 分钟送达 · 配送
              {{ formatYuan(shop.deliveryFeeFen) }}
            </p>
            <p class="mt-1 text-sm text-gray-500">{{ shop.announcement }}</p>
            <div class="mt-2 flex flex-wrap gap-1">
              <el-tag v-for="service in shop.services" :key="service" size="small" effect="plain">
                {{ service }}
              </el-tag>
            </div>
          </div>
        </div>
      </section>

      <!-- 三栏点餐区 -->
      <div class="mt-4 grid gap-4 lg:grid-cols-[180px_1fr_300px]">
        <!-- 菜品分类侧栏 -->
        <aside class="rounded-xl bg-white p-3 lg:sticky lg:top-4 lg:self-start">
          <ul class="space-y-1">
            <li
              v-for="group in groups"
              :key="group"
              class="cursor-pointer rounded px-3 py-2 text-sm"
              :class="activeGroup === group ? 'bg-brand-light text-brand' : 'text-gray-600 hover:bg-gray-50'"
              @click="scrollToGroup(group)"
            >
              {{ group }}
            </li>
          </ul>
        </aside>

        <!-- 菜品列表 -->
        <section
          ref="listRef"
          class="max-h-[620px] space-y-4 overflow-y-auto rounded-xl bg-white p-4"
          @scroll="onScroll"
        >
          <div v-for="group in groups" :key="group" :data-group="group">
            <p class="mb-3 text-sm font-semibold text-gray-800">{{ group }}</p>
            <div
              v-for="dish in dishesOf(group)"
              :key="dish.id"
              class="mb-3 flex gap-3 rounded-lg border border-gray-100 p-3 last:mb-0"
            >
              <ThumbImage :src="dish.imageUrl" :name="dish.name" class="h-20 w-20 shrink-0" />
              <div class="min-w-0 flex-1">
                <p class="font-medium text-gray-900">{{ dish.name }}</p>
                <p class="mt-1 truncate text-xs text-gray-500">{{ dish.description }}</p>
                <p class="mt-1 text-xs text-gray-500">
                  月售 {{ dish.monthlySales }} · 好评率 {{ dish.praiseRate }}%
                </p>
                <div class="mt-2 flex items-center justify-between">
                  <div>
                    <span class="text-accent">{{ formatYuan(dish.priceFen) }}</span>
                    <span
                      v-if="dish.originalPriceFen > dish.priceFen"
                      class="ml-1 text-xs text-gray-400 line-through"
                    >
                      {{ formatYuan(dish.originalPriceFen) }}
                    </span>
                  </div>
                  <div class="flex items-center gap-2">
                    <el-tag v-if="dish.soldOut" size="small" type="info">已售罄</el-tag>
                    <DishStepper
                      :quantity="quantityOf(dish.id)"
                      :disabled="dish.soldOut"
                      @change="(quantity) => changeQuantity(dish, quantity)"
                    />
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>

        <!-- 本店购物车栏 -->
        <aside class="rounded-xl bg-white p-4 lg:sticky lg:top-4 lg:self-start">
          <p class="mb-3 text-sm font-semibold text-gray-800">购物车</p>
          <div v-if="shopItems.length === 0" class="py-8 text-center text-sm text-gray-400">
            还没有选购商品
          </div>
          <template v-else>
            <div
              v-for="item in shopItems"
              :key="item.dishId"
              class="mb-3 flex items-center justify-between gap-2"
            >
              <div class="min-w-0">
                <p class="truncate text-sm">{{ item.dishName }}</p>
                <p class="text-xs text-gray-500">{{ formatYuan(item.priceFen) }}</p>
              </div>
              <DishStepper
                :quantity="item.quantity"
                @change="(quantity) => changeQuantityById(item.dishId, quantity)"
              />
            </div>
            <div class="border-t border-dashed border-gray-200 pt-3 text-sm">
              <p class="flex justify-between">
                <span class="text-gray-500">商品小计</span>
                <span>{{ formatYuan(cartStore.goodsAmountFen) }}</span>
              </p>
              <p class="mt-1 flex justify-between">
                <span class="text-gray-500">配送费</span>
                <span>{{ formatYuan(shop.deliveryFeeFen) }}</span>
              </p>
            </div>
            <el-button class="mt-3 w-full" size="small" @click="clearShopCart">
              清空购物车
            </el-button>
          </template>

          <div class="mt-4 rounded-lg bg-brand-light p-3 text-xs text-gray-700">
            <p class="font-medium text-brand">本店优惠</p>
            <p v-for="promotion in shop.promotions" :key="promotion" class="mt-1">
              · {{ promotion }}
            </p>
          </div>

          <el-button
            class="mt-4 w-full"
            type="primary"
            :disabled="shopItems.length === 0 || !cartStore.meetsMinOrder"
            @click="goCheckout"
          >
            <span v-if="shopItems.length === 0">去结算</span>
            <span v-else-if="cartStore.meetsMinOrder">去结算</span>
            <span v-else>还差 {{ formatYuan(cartStore.gapToMinOrderFen) }} 起送</span>
          </el-button>
        </aside>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import 'element-plus/theme-chalk/el-message-box.css'
import ThumbImage from '@/components/ThumbImage.vue'
import DishStepper from '@/components/DishStepper.vue'
import SkeletonBlock from '@/components/SkeletonBlock.vue'
import { getShop, getShopDishes } from '@/api/catalog'
import { useCartStore } from '@/stores/cart'
import type { Dish, Shop } from '@/types'
import { formatDistance } from '@/utils/format'
import { formatYuan } from '@/utils/money'

const route = useRoute()
const router = useRouter()
const cartStore = useCartStore()

const shopId = Number(route.params.id)
const shop = ref<Shop>({
  id: shopId,
  name: '',
  logoUrl: '',
  categoryId: 0,
  categoryName: '',
  rating: 0,
  monthlySales: 0,
  minOrderAmountFen: 0,
  deliveryFeeFen: 0,
  deliveryMinutes: 0,
  distanceMeter: 0,
  announcement: '',
  tags: [],
  services: [],
  status: 'OPEN',
  promotions: [],
})
const dishes = ref<Dish[]>([])
const loading = ref(true)
const favorite = ref(false)
const activeGroup = ref('')
const listRef = ref<HTMLElement | null>(null)

const groups = computed(() => [...new Set(dishes.value.map((dish) => dish.groupName))])
const shopItems = computed(() =>
  cartStore.cart.shopId === shopId ? cartStore.cart.items : [],
)
const quantityMap = computed(() => {
  const map = new Map<number, number>()
  shopItems.value.forEach((item) => map.set(item.dishId, item.quantity))
  return map
})

function dishesOf(group: string): Dish[] {
  return dishes.value.filter((dish) => dish.groupName === group)
}

function quantityOf(dishId: number): number {
  return quantityMap.value.get(dishId) ?? 0
}

function isCrossShop(result: { ok: boolean; code?: number }): boolean {
  return cartStore.isCrossShopError(result)
}

async function changeQuantity(dish: Dish, quantity: number): Promise<void> {
  const current = quantityOf(dish.id)
  if (quantity === current) return
  if (quantity > current) {
    await addDish(dish.id, quantity - current)
  } else {
    await cartStore.setQuantity(dish.id, quantity)
  }
}

async function changeQuantityById(dishId: number, quantity: number): Promise<void> {
  await cartStore.setQuantity(dishId, quantity)
}

/** 加购：跨商家时先确认清空，用户取消则保持原购物车 */
async function addDish(dishId: number, quantity = 1): Promise<void> {
  const result = await cartStore.add(dishId, quantity)
  if (result.ok) return
  if (isCrossShop(result)) {
    try {
      await ElMessageBox.confirm(
        '购物车中有其他商家的商品，清空后才能加购本店商品。',
        '提示',
        { confirmButtonText: '清空并加购', cancelButtonText: '取消' },
      )
    } catch {
      return
    }
    const replaced = await cartStore.replaceWith(dishId, quantity)
    if (!replaced.ok) ElMessage.error(replaced.message ?? '加购失败')
    return
  }
  ElMessage.error(result.message ?? '加购失败')
}

async function clearShopCart(): Promise<void> {
  await cartStore.clear()
}

function goCheckout(): void {
  void router.push({ name: 'checkout' })
}

function toggleFavorite(): void {
  favorite.value = !favorite.value
  ElMessage.success(favorite.value ? '已收藏该商家' : '已取消收藏')
}

function share(): void {
  ElMessage.info('链接已复制，快分享给同学吧')
}

function scrollToGroup(group: string): void {
  activeGroup.value = group
  const container = listRef.value
  const target = container?.querySelector<HTMLElement>(`[data-group="${group}"]`)
  if (container && target) {
    container.scrollTo({ top: target.offsetTop - container.offsetTop, behavior: 'smooth' })
  }
}

/** 滚动列表时反查当前分组，侧栏自动高亮 */
function onScroll(): void {
  const container = listRef.value
  if (!container) return
  const sections = Array.from(container.querySelectorAll<HTMLElement>('[data-group]'))
  const current = sections.find(
    (section) => section.offsetTop - container.offsetTop >= container.scrollTop - 20,
  )
  if (current) activeGroup.value = current.dataset.group ?? ''
}

onMounted(async () => {
  await cartStore.refresh()
  shop.value = await getShop(shopId)
  dishes.value = await getShopDishes(shopId)
  loading.value = false
  activeGroup.value = groups.value[0] ?? ''
  await nextTick()
})
</script>
