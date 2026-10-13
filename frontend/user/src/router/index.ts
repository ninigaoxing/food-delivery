import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes: RouteRecordRaw[] = [
  { path: '/', name: 'home', component: () => import('@/views/HomeView.vue') },
  { path: '/category', name: 'category', component: () => import('@/views/CategoryView.vue') },
  { path: '/shop/:id', name: 'shop', component: () => import('@/views/ShopView.vue') },
  { path: '/cart', name: 'cart', component: () => import('@/views/CartView.vue') },
  {
    path: '/checkout',
    name: 'checkout',
    component: () => import('@/views/CheckoutView.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/pay/result/:orderNo',
    name: 'pay-result',
    component: () => import('@/views/PayResultView.vue'),
  },
  {
    path: '/orders',
    name: 'orders',
    component: () => import('@/views/OrdersView.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/orders/:orderNo',
    name: 'order-detail',
    component: () => import('@/views/OrderDetailView.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/profile',
    name: 'profile',
    component: () => import('@/views/ProfileView.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/profile/address',
    name: 'address',
    component: () => import('@/views/AddressView.vue'),
    meta: { requiresAuth: true },
  },
  { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFoundView.vue') },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

/**
 * 鉴权守卫：登录功能接入前保持关闭（VITE_AUTH_ENABLED=false），
 * 避免所有页面被强制跳转登录页。
 */
const authEnabled = import.meta.env.VITE_AUTH_ENABLED === 'true'

router.beforeEach(async (to) => {
  if (!authEnabled || !to.meta.requiresAuth) return true

  const userStore = useUserStore()
  if (!userStore.loaded) await userStore.load()
  if (userStore.loggedIn) return true

  return { name: 'home', query: { redirect: to.fullPath } }
})

export default router
