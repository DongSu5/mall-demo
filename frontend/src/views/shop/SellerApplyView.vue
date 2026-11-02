<template>
  <div v-loading="loading" class="page container narrow">
    <div class="intro">
      <div class="intro-copy">
        <h1>在优选商城开店</h1>
        <p>提交店铺资料，平台审核通过后即可上架商品、处理订单。</p>
      </div>
      <ol class="intro-steps">
        <li><b>一</b>提交申请</li>
        <li><b>二</b>平台审核</li>
        <li><b>三</b>上架商品</li>
        <li><b>四</b>接单发货</li>
      </ol>
    </div>

    <section v-if="store" class="surface status-card">
      <div class="status-head">
        <div>
          <div class="label muted">我的店铺</div>
          <h2>{{ store.name }}</h2>
        </div>
        <span class="stamp" :class="stampClass(store.status)">
          {{ STORE_STATUS_TEXT[store.status] }}
        </span>
      </div>

      <p v-if="store.description" class="desc muted">{{ store.description }}</p>

      <el-alert
        v-if="store.status === 'PENDING'"
        title="申请已提交，请等待平台管理员审核"
        description="审核通过后，你的账号会自动升级为商家，可在「商家中心」管理店铺。"
        type="warning"
        :closable="false"
        show-icon
      />
      <el-alert
        v-else-if="store.status === 'REJECTED'"
        title="申请未通过"
        :description="store.rejectReason || '平台未填写驳回原因，你可以修改资料后重新提交。'"
        type="error"
        :closable="false"
        show-icon
      />
      <el-alert
        v-else-if="store.status === 'ACTIVE'"
        title="店铺营业中"
        description="你可以进入商家中心管理商品与订单。"
        type="success"
        :closable="false"
        show-icon
      />
      <el-alert
        v-else
        title="店铺已被平台封禁"
        description="如有疑问请联系平台管理员。"
        type="error"
        :closable="false"
        show-icon
      />

      <div class="status-actions">
        <el-button v-if="store.status === 'ACTIVE'" type="primary" @click="enterConsole">进入商家中心</el-button>
        <el-button v-else @click="refresh">刷新审核状态</el-button>
        <el-button v-if="store.status === 'REJECTED' || store.status === 'BANNED'" link type="primary" @click="startReapply">
          修改资料重新提交
        </el-button>
      </div>
    </section>

    <section v-if="showForm" class="surface form-card">
      <div class="section-title">{{ store ? '修改店铺资料' : '填写店铺信息' }}</div>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="店铺名称" prop="name">
          <el-input v-model="form.name" maxlength="50" show-word-limit placeholder="例如：山野手作" />
        </el-form-item>
        <el-form-item label="店铺 Logo 地址">
          <el-input v-model="form.logo" placeholder="选填，粘贴图片 URL" />
        </el-form-item>
        <el-form-item label="店铺简介">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            maxlength="255"
            show-word-limit
            placeholder="介绍你的店铺主营商品与特色"
          />
        </el-form-item>
      </el-form>
      <el-button type="primary" size="large" :loading="submitting" @click="submit">
        提交申请
      </el-button>
      <p class="hint muted">提交后平台管理员会在后台看到你的申请。</p>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { applyStore, myStore } from '@/api/store'
import { useAuthStore } from '@/stores/auth'
import { STORE_STATUS_TEXT } from '@/utils/format'
import type { StoreInfo } from '@/types'

const router = useRouter()
const auth = useAuthStore()

const store = ref<StoreInfo | null>(null)
const loading = ref(false)
const submitting = ref(false)
const reapply = ref(false)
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

const STAMP_CLASS: Record<string, string> = {
  PENDING: 'stamp--ship',
  ACTIVE: 'stamp--done',
  REJECTED: 'stamp--pay',
  BANNED: 'stamp--cancel'
}

function stampClass(status: string) {
  return STAMP_CLASS[status] || 'stamp--cancel'
}

const showForm = computed(() => !store.value || reapply.value)

async function load() {
  loading.value = true
  try {
    store.value = await myStore()
  } finally {
    loading.value = false
  }
}

function fillForm(source: StoreInfo) {
  form.name = source.name
  form.logo = source.logo || ''
  form.description = source.description || ''
}

function startReapply() {
  if (store.value) fillForm(store.value)
  reapply.value = true
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    store.value = await applyStore({
      name: form.name,
      logo: form.logo || undefined,
      description: form.description || undefined
    })
    reapply.value = false
    ElMessage.success('申请已提交，请等待平台审核')
  } finally {
    submitting.value = false
  }
}

async function refresh() {
  await load()
  if (store.value?.status === 'ACTIVE') {
    await auth.refreshMe()
    ElMessage.success('审核已通过，账号已升级为商家')
  } else if (store.value?.status === 'PENDING') {
    ElMessage.info('仍在审核中，请稍后再试')
  }
}

async function enterConsole() {
  await auth.refreshMe()
  router.push('/merchant')
}

onMounted(async () => {
  await load()
  if (store.value) fillForm(store.value)
})
</script>

<style scoped>
.narrow {
  max-width: 860px;
}

.intro {
  display: flex;
  justify-content: space-between;
  gap: 32px;
  padding: 38px 40px;
  margin-bottom: 18px;
  color: #fff;
  border-radius: 12px;
  background:
    radial-gradient(circle at 88% 12%, rgba(255, 255, 255, 0.08), transparent 42%),
    linear-gradient(135deg, #1d3354, #2b466e);
}

.intro h1 {
  font-family: var(--font-display);
  font-size: 30px;
  font-weight: 700;
  letter-spacing: 1px;
}

.intro p {
  color: #c7d1de;
  font-size: 14px;
  max-width: 460px;
  line-height: 1.8;
  margin-top: 12px;
}

.intro-steps {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 12px;
  font-size: 13px;
  color: #e6ebf1;
  min-width: 150px;
  padding: 0;
  margin: 0;
}

.intro-steps li {
  display: flex;
  align-items: center;
  gap: 12px;
}

.intro-steps b {
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 15px;
  width: 26px;
  height: 26px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 5px;
  background: rgba(255, 255, 255, 0.1);
  color: #f0c4b4;
  border: 1px solid rgba(255, 255, 255, 0.16);
}

.status-card,
.form-card {
  padding: 26px 30px;
  margin-bottom: 18px;
}

.status-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.label {
  font-size: 12px;
}

.status-head h2 {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 700;
  margin-top: 6px;
}

.desc {
  font-size: 13px;
  margin: 12px 0;
  line-height: 1.7;
}

.status-card :deep(.el-alert) {
  margin: 16px 0;
}

.status-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.section-title {
  font-family: var(--font-display);
  font-size: 17px;
  font-weight: 700;
  margin-bottom: 20px;
}

.hint {
  font-size: 12px;
  margin-top: 10px;
}

@media (max-width: 720px) {
  .intro {
    flex-direction: column;
    padding: 28px;
  }

  .intro-steps {
    flex-direction: row;
    flex-wrap: wrap;
  }
}
</style>
