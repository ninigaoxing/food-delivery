<template>
  <div class="mx-auto w-full max-w-[1200px] px-4 py-16">
    <EmptyState
      title="页面走丢了"
      description="你访问的页面不存在，先去点个外卖吧"
      button-text="回到首页"
      icon="🧭"
      @action="goHome"
    />
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'

const router = useRouter()

function goHome(): void {
  void router.push({ name: 'home' })
}
</script>
