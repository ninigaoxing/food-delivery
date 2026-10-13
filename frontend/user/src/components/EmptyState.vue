<template>
  <div class="flex flex-col items-center justify-center rounded-xl bg-white py-14 text-center">
    <div class="mb-4 flex h-24 w-24 items-center justify-center rounded-full bg-brand-light text-brand">
      <span class="text-3xl">{{ icon }}</span>
    </div>
    <p class="text-base font-medium text-gray-800">{{ title }}</p>
    <p class="mt-1 text-sm text-gray-500">{{ description }}</p>
    <el-button v-if="buttonText" type="primary" class="mt-5" @click="emit('action')">
      {{ buttonText }}
    </el-button>
  </div>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{ title: string; description?: string; buttonText?: string; icon?: string }>(),
  { description: '', buttonText: '', icon: '🍱' },
)

const emit = defineEmits<{ action: [] }>()
</script>
