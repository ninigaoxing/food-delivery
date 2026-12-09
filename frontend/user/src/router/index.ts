import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { AUTH_ENABLED, getToken } from '@/utils/auth'

const routes: RouteRecordRaw[] = [
  { path: '/', name: 'home', component: () => import('@/views/HomeView.vue') },
  { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
  { path: '/assistant', name: 'assistant', component: () => import('@/views/AssistantView.vue') },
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
 * 鉴权守卫由 VITE_AUTH_ENABLED 控制（默认 false，保持免登录联调）。
 *
 * <p>开启后除登录页外全部要求登录：后端 `security.enabled=true` 时 `/api/**` 全部需要 JWT，
 * 前端若只守卫部分页面，首页仍会因目录接口 401 被反复踢回登录页。</p>
 */
router.beforeEach(async (to) => {
  if (!AUTH_ENABLED) return true

  if (to.name === 'login') {
    if (!getToken()) return true
    const userStore = useUserStore()
    if (!userStore.loaded) await userStore.load()
    return userStore.loggedIn ? { name: 'home' } : true
  }

  if (!getToken()) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  const userStore = useUserStore()
  if (!userStore.loaded) await userStore.load()
  if (userStore.loggedIn) return true

  return { name: 'login', query: { redirect: to.fullPath } }
})

export default router
