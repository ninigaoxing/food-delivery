<template>
  <footer class="mt-10 bg-white">
    <div class="h-px w-full bg-gray-200" />
    <div class="mx-auto grid w-full max-w-[1200px] gap-8 px-4 py-10 md:grid-cols-4">
      <div>
        <div class="flex items-center gap-2">
          <span class="flex h-8 w-8 items-center justify-center rounded-lg bg-brand text-white">
            校
          </span>
          <span class="font-semibold text-gray-900">校园外卖</span>
        </div>
        <p class="mt-3 text-sm text-gray-500">
          专注校园配送，30 分钟送达宿舍楼，覆盖全国 200 所高校。
        </p>
      </div>
      <div v-for="column in columns" :key="column.title">
        <p class="mb-3 text-sm font-semibold text-gray-800">{{ column.title }}</p>
        <ul class="space-y-2">
          <li v-for="link in column.links" :key="link" class="text-sm text-gray-500">
            {{ link }}
          </li>
        </ul>
      </div>
    </div>
    <div class="h-px w-full bg-gray-200" />
    <p class="py-4 text-center text-xs text-gray-400">
      2026 CampusEats 校园外卖 · 仅供产品原型演示
    </p>
  </footer>
</template>

<script setup lang="ts">
const columns = [
  { title: '关于我们', links: ['关于校园外卖', '加入我们', '联系我们'] },
  { title: '商家服务', links: ['商家入驻', '配送服务', '营销中心'] },
  { title: '用户帮助', links: ['帮助中心', '配送说明', '意见反馈'] },
]
</script>
