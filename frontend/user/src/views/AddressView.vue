<template>
  <div class="mx-auto w-full max-w-[1200px] px-4 py-6">
    <div class="mb-4 flex items-center justify-between rounded-xl bg-white p-4">
      <div>
        <h1 class="text-lg font-semibold text-gray-900">收货地址</h1>
        <p class="mt-1 text-sm text-gray-500">
          共 {{ addressStore.total }} 个收货地址 · {{ addressStore.defaultCount }} 个默认地址
        </p>
      </div>
      <el-button type="primary" @click="openCreate">新增地址</el-button>
    </div>

    <SkeletonBlock v-if="addressStore.loading" :rows="3" />

    <EmptyState
      v-else-if="addressStore.list.length === 0"
      title="还没有收货地址"
      description="新增一个地址，点餐更方便"
      button-text="新增地址"
      icon="📍"
      @action="openCreate"
    />

    <div v-else class="rounded-xl bg-white p-4">
      <el-table :data="addressStore.list" style="width: 100%">
        <el-table-column label="收货人" width="120" prop="receiver" />
        <el-table-column label="手机号" width="140">
          <template #default="{ row }">{{ maskPhone(row.phone) }}</template>
        </el-table-column>
        <el-table-column label="地址" min-width="240">
          <template #default="{ row }">
            {{ row.campus }} {{ row.building }} {{ row.detail }}
          </template>
        </el-table-column>
        <el-table-column label="标签" width="100">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.tag }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="默认" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.isDefault" size="small" type="success">默认</el-tag>
            <el-button v-else link @click="makeDefault(row.id)">设为默认</el-button>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <AddressDialog
      v-model="dialogVisible"
      :address="editing"
      :submitting="submitting"
      @submit="save"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import 'element-plus/theme-chalk/el-message-box.css'
import SkeletonBlock from '@/components/SkeletonBlock.vue'
import EmptyState from '@/components/EmptyState.vue'
import AddressDialog from '@/components/AddressDialog.vue'
import { useAddressStore } from '@/stores/address'
import type { Address, AddressPayload } from '@/types'
import { maskPhone } from '@/utils/format'

const addressStore = useAddressStore()

const dialogVisible = ref(false)
const submitting = ref(false)
const editing = ref<Address | null>(null)

function openCreate(): void {
  editing.value = null
  dialogVisible.value = true
}

function openEdit(row: unknown): void {
  editing.value = row as Address
  dialogVisible.value = true
}

async function save(payload: AddressPayload): Promise<void> {
  submitting.value = true
  try {
    await addressStore.save(editing.value?.id ?? null, payload)
    dialogVisible.value = false
    ElMessage.success('地址已保存')
  } finally {
    submitting.value = false
  }
}

async function makeDefault(addressId: number): Promise<void> {
  await addressStore.makeDefault(addressId)
  ElMessage.success('已设为默认地址')
}

async function remove(addressId: number): Promise<void> {
  try {
    await ElMessageBox.confirm('确定要删除该地址吗？', '提示', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  await addressStore.remove(addressId)
  ElMessage.success('地址已删除')
}

onMounted(() => {
  void addressStore.load()
})
</script>
