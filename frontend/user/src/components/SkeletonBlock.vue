<template>
  <div class="animate-pulse rounded-lg bg-white p-4">
    <div v-for="row in rows" :key="row" class="mb-3 flex items-center gap-4 last:mb-0">
      <div class="h-16 w-16 shrink-0 rounded-lg bg-gray-200" />
      <div class="flex-1 space-y-2">
        <div class="h-4 w-1/3 rounded bg-gray-200" />
        <div class="h-3 w-2/3 rounded bg-gray-100" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
withDefaults(defineProps<{ rows?: number }>(), { rows: 3 })
</script>
