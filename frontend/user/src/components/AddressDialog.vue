<template>
  <el-dialog
    :model-value="modelValue"
    :title="address ? '编辑收货地址' : '新增收货地址'"
    width="480px"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
      <el-form-item label="收货人" prop="receiver">
        <el-input v-model="form.receiver" placeholder="请输入收货人姓名" />
      </el-form-item>
      <el-form-item label="手机号" prop="phone">
        <el-input v-model="form.phone" maxlength="11" placeholder="请输入 11 位手机号" />
      </el-form-item>
      <el-form-item label="校区" prop="campus">
        <el-input v-model="form.campus" placeholder="如：XX大学" />
      </el-form-item>
      <el-form-item label="楼栋" prop="building">
        <el-input v-model="form.building" placeholder="如：紫荆6号楼" />
      </el-form-item>
      <el-form-item label="详细地址" prop="detail">
        <el-input v-model="form.detail" placeholder="如：A 座 512 宿舍" />
      </el-form-item>
      <el-form-item label="标签">
        <el-radio-group v-model="form.tag">
          <el-radio value="宿舍">宿舍</el-radio>
          <el-radio value="教学楼">教学楼</el-radio>
          <el-radio value="其他">其他</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="默认地址">
        <el-switch v-model="form.isDefault" />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import type { Address, AddressPayload } from '@/types'

const props = defineProps<{
  modelValue: boolean
  address: Address | null
  submitting?: boolean
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  submit: [payload: AddressPayload]
}>()

const formRef = ref<FormInstance>()
const form = reactive<AddressPayload>({
  receiver: '',
  phone: '',
  campus: '',
  building: '',
  detail: '',
  tag: '宿舍',
  isDefault: false,
})

const rules: FormRules<AddressPayload> = {
  receiver: [{ required: true, message: '请输入收货人姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '请输入正确的手机号', trigger: 'blur' },
  ],
  campus: [{ required: true, message: '请输入校区', trigger: 'blur' }],
  building: [{ required: true, message: '请输入楼栋', trigger: 'blur' }],
  detail: [{ required: true, message: '请输入详细地址', trigger: 'blur' }],
}

watch(
  () => [props.modelValue, props.address] as const,
  ([visible, address]) => {
    if (!visible) return
    form.receiver = address?.receiver ?? ''
    form.phone = address?.phone ?? ''
    form.campus = address?.campus ?? 'XX大学'
    form.building = address?.building ?? ''
    form.detail = address?.detail ?? ''
    form.tag = address?.tag ?? '宿舍'
    form.isDefault = address?.isDefault ?? false
    formRef.value?.clearValidate()
  },
  { immediate: true },
)

async function submit(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  emit('submit', { ...form })
}
</script>
