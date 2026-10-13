<template>
  <div class="flex items-center gap-2">
    <template v-if="quantity > 0">
      <el-button
        circle
        size="small"
        :disabled="disabled"
        @click.stop="emit('change', quantity - 1)"
      >
        -
      </el-button>
      <span class="min-w-4 text-center text-sm">{{ quantity }}</span>
    </template>
    <el-button
      type="primary"
      circle
      size="small"
      :disabled="disabled"
      @click.stop="emit('change', quantity + 1)"
    >
      +
    </el-button>
  </div>
</template>

<script setup lang="ts">
withDefaults(defineProps<{ quantity?: number; disabled?: boolean }>(), {
  quantity: 0,
  disabled: false,
})

const emit = defineEmits<{ change: [quantity: number] }>()
</script>
