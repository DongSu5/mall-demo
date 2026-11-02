<template>
  <div v-loading="loading" class="store-page">
    <template v-if="store">
      <section class="panel head-card">
        <div class="logo">
          <img v-if="store.logo" :src="store.logo" alt="logo" />
          <span v-else>{{ store.name.slice(0, 1) }}</span>
        </div>
        <div class="head-info">
          <h2>{{ store.name }}</h2>
          <p class="muted">{{ store.description || '还没有填写店铺简介' }}</p>
          <div class="meta">
            <el-tag :type="STORE_STATUS_TAG[store.status]">{{ STORE_STATUS_TEXT[store.status] }}</el-tag>
            <span class="muted small">开店时间 {{ formatDateTime(store.createdAt) }}</span>
          </div>
        </div>
      </section>

      <section class="panel form-card">
        <div class="section-title">店铺资料</div>
        <el-alert
          v-if="store.status === 'BANNED'"
          title="店铺已被封禁，暂时无法修改资料"
          type="error"
          :closable="false"
          show-icon
          class="alert"
        />
        <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" :disabled="!editable">
          <el-form-item label="店铺名称" prop="name">
            <el-input v-model="form.name" maxlength="50" show-word-limit />
          </el-form-item>
          <el-form-item label="Logo 地址">
            <el-input v-model="form.logo" placeholder="选填，图片 URL" />
          </el-form-item>
          <el-form-item label="店铺简介">
            <el-input v-model="form.description" type="textarea" :rows="4" maxlength="255" show-word-limit />
          </el-form-item>
        </el-form>
        <div class="actions">
          <el-button type="primary" :loading="saving" :disabled="!editable" @click="save">保存修改</el-button>
        </div>
      </section>
    </template>

    <div v-else-if="!loading" class="empty-block panel">
      <p>你还没有店铺</p>
      <el-button type="primary" @click="router.push('/shop/seller')">去申请开店</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { myStore, updateMyStore } from '@/api/store'
import { formatDateTime, STORE_STATUS_TAG, STORE_STATUS_TEXT } from '@/utils/format'
import type { StoreInfo } from '@/types'

const router = useRouter()

const store = ref<StoreInfo | null>(null)
const loading = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()

const form = reactive({
  name: '',
  logo: '',
  description: ''
})

const rules: FormRules = {
  name: [
    { required: true, message: '请输入店铺名称', trigger: 'blur' },
    { min: 2, max: 50, message: '店铺名称需 2-50 个字符', trigger: 'blur' }
  ]
}

const editable = computed(() => store.value?.status !== 'BANNED')

async function load() {
  loading.value = true
  try {
    store.value = await myStore()
    if (store.value) {
      form.name = store.value.name
      form.logo = store.value.logo || ''
      form.description = store.value.description || ''
    }
  } finally {
    loading.value = false
  }
}

async function save() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    store.value = await updateMyStore({
      name: form.name,
      logo: form.logo || undefined,
      description: form.description || undefined
    })
    ElMessage.success('店铺资料已更新')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.store-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
  max-width: 900px;
}

.head-card {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 24px 28px;
}

.logo {
  width: 72px;
  height: 72px;
  border-radius: 16px;
  background: linear-gradient(135deg, var(--brand), #ff9a62);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30px;
  font-weight: 700;
  overflow: hidden;
  flex-shrink: 0;
}

.logo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.head-info {
  flex: 1;
  min-width: 0;
}

.head-info h2 {
  font-size: 22px;
  margin-bottom: 6px;
}

.head-info p {
  font-size: 13px;
  line-height: 1.6;
}

.meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 10px;
}

.small {
  font-size: 12px;
}

.form-card {
  padding: 24px 28px;
}

.section-title {
  font-size: 16px;
  font-weight: 700;
  margin-bottom: 20px;
}

.alert {
  margin-bottom: 18px;
}

.actions {
  display: flex;
  justify-content: flex-end;
}
</style>
