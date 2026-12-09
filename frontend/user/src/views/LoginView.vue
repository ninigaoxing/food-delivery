<template>
  <div class="mx-auto flex w-full max-w-[1200px] justify-center px-4 py-16">
    <div class="w-full max-w-[420px] rounded-xl bg-white p-8 shadow-sm">
      <h1 class="text-xl font-semibold text-gray-900">登录校园外卖</h1>
      <p class="mt-2 text-sm text-gray-500">登录后可下单、查看订单与优惠券</p>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        class="mt-6"
        label-position="top"
        @submit.prevent="submit"
      >
        <el-form-item label="账号" prop="username">
          <el-input
            v-model="form.username"
            size="large"
            placeholder="请输入手机号"
            autocomplete="username"
          />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            size="large"
            placeholder="请输入密码"
            autocomplete="current-password"
            show-password
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-button type="primary" size="large" class="w-full" :loading="loading" @click="submit">
          登录
        </el-button>
      </el-form>

      <div class="mt-4 rounded-lg bg-brand-light p-3 text-xs text-gray-600">
        演示账号：13800138000 / 123456
      </div>

      <p class="mt-4 text-center text-sm text-gray-500">
        还没账号？<RouterLink class="text-brand" to="/">先去逛逛</RouterLink>
      </p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import { useUserStore } from '@/stores/user'
import { useCartStore } from '@/stores/cart'
import { BusinessError } from '@/utils/request'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const cartStore = useCartStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: '13800138000', password: '' })

const rules: FormRules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

/** 只接受站内路径，避免 ?redirect=//evil.com 之类的开放跳转。 */
function safeRedirect(): string {
  const target = route.query.redirect
  if (typeof target !== 'string') return '/'
  return target.startsWith('/') && !target.startsWith('//') ? target : '/'
}

async function submit(): Promise<void> {
  if (loading.value) return
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await userStore.login(form.username.trim(), form.password)
    // 登录后同步购物车（App 启动时因未登录跳过了这次请求）
    void cartStore.refresh().catch(() => undefined)
    ElMessage.success('登录成功')
    await router.replace(safeRedirect())
  } catch (error) {
    ElMessage.error(error instanceof BusinessError ? error.message : '登录失败，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>
