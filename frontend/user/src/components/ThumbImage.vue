<template>
  <div
    class="flex items-center justify-center overflow-hidden bg-gradient-to-br from-brand-light to-gray-100 text-brand"
    :class="[rounded ? 'rounded-lg' : '']"
  >
    <img v-if="src" :src="src" :alt="name" class="h-full w-full object-cover" />
    <span v-else class="font-semibold">{{ initial }}</span>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{ src?: string; name?: string; rounded?: boolean }>(),
  { src: '', name: '', rounded: true },
)

/** 原型中的图片位均为占位块：无图时展示名称首字，避免外链图片不可用 */
const initial = computed(() => (props.name ? props.name.slice(0, 1) : '校'))
</script>
