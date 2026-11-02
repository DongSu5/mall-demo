<template>
  <div v-loading="loading" class="edit-page">
    <div class="page-head">
      <div>
        <h2>{{ isEdit ? '编辑商品' : '发布商品' }}</h2>
        <p class="muted">商品会归属到你的店铺，SKU 各自维护价格与库存。</p>
      </div>
      <el-button @click="router.push('/merchant/products')">返回列表</el-button>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="panel form-card">
      <el-form-item label="商品名称" prop="name">
        <el-input v-model="form.name" maxlength="200" show-word-limit placeholder="请输入商品名称" />
      </el-form-item>
      <el-form-item label="副标题">
        <el-input v-model="form.subtitle" maxlength="300" show-word-limit placeholder="一句话卖点" />
      </el-form-item>
      <el-form-item label="商品分类" prop="categoryId">
        <el-select v-model="form.categoryId" placeholder="请选择分类" class="w-full">
          <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="主图地址">
        <el-input v-model="form.mainImage" placeholder="图片 URL，选填" />
      </el-form-item>
      <el-form-item label="商品详情">
        <el-input
          v-model="form.detail"
          type="textarea"
          :rows="5"
          placeholder="支持简单的 HTML，例如 <p>产品参数……</p>"
        />
      </el-form-item>
      <el-form-item label="上架状态">
        <el-radio-group v-model="form.status">
          <el-radio value="DRAFT">草稿</el-radio>
          <el-radio value="ON_SALE">立即上架</el-radio>
          <el-radio value="OFF_SALE">暂不上架</el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>

    <section class="panel sku-card">
      <div class="sku-head">
        <div>
          <h3>规格与库存</h3>
          <p class="muted small">每一行是一个可购买的 SKU，例如「颜色: 黑色 / 128G」。</p>
        </div>
        <el-button type="primary" plain @click="addSku">
          <el-icon><Plus /></el-icon>
          添加规格
        </el-button>
      </div>

      <div class="sku-table">
        <div class="sku-row sku-row-head">
          <span>规格名</span>
          <span>规格值</span>
          <span>价格（元）</span>
          <span>库存</span>
          <span></span>
        </div>
        <div v-for="(sku, index) in form.skus" :key="index" class="sku-row">
          <el-input v-model="sku.key" placeholder="规格" maxlength="20" />
          <el-input v-model="sku.value" placeholder="例如：黑色 / 128G" maxlength="50" />
          <el-input-number v-model="sku.price" :min="0.01" :precision="2" :step="1" :controls="false" class="num" />
          <el-input-number v-model="sku.stock" :min="0" :step="1" :precision="0" :controls="false" class="num" />
          <el-button link type="danger" :disabled="form.skus.length <= 1" @click="removeSku(index)">删除</el-button>
        </div>
      </div>
    </section>

    <div class="footer-bar">
      <el-button @click="router.push('/merchant/products')">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">
        {{ isEdit ? '保存修改' : '发布商品' }}
      </el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { listCategories } from '@/api/category'
import { createProduct, getMerchantProduct, updateProduct } from '@/api/product'
import type { ProductPayload, SkuPayload } from '@/api/product'
import type { Category, ProductStatus } from '@/types'

interface SkuForm {
  key: string
  value: string
  price: number
  stock: number
}

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => !!route.params.id)
const categories = ref<Category[]>([])
const loading = ref(false)
const submitting = ref(false)
const formRef = ref<FormInstance>()

const form = reactive({
  name: '',
  subtitle: '',
  categoryId: undefined as number | undefined,
  mainImage: '',
  detail: '',
  status: 'DRAFT' as ProductStatus,
  skus: [{ key: '规格', value: '默认', price: 1, stock: 0 }] as SkuForm[]
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入商品名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择商品分类', trigger: 'change' }]
}

function addSku() {
  form.skus.push({ key: '规格', value: '', price: 1, stock: 0 })
}

function removeSku(index: number) {
  form.skus.splice(index, 1)
}

function parseSpecs(specs?: string): { key: string; value: string } {
  if (!specs) return { key: '规格', value: '' }
  try {
    const obj = JSON.parse(specs) as Record<string, string>
    const entries = Object.entries(obj)
    if (!entries.length) return { key: '规格', value: '' }
    return { key: entries[0][0], value: entries[0][1] }
  } catch {
    return { key: '规格', value: specs }
  }
}

async function load() {
  loading.value = true
  try {
    categories.value = await listCategories()
    if (isEdit.value) {
      const product = await getMerchantProduct(Number(route.params.id))
      form.name = product.name
      form.subtitle = product.subtitle || ''
      form.categoryId = product.categoryId
      form.mainImage = product.mainImage || ''
      form.detail = product.detail || ''
      form.status = product.status
      form.skus = (product.skus ?? []).map((sku) => {
        const parsed = parseSpecs(sku.specs)
        return { key: parsed.key, value: parsed.value, price: Number(sku.price), stock: sku.stock }
      })
      if (!form.skus.length) {
        form.skus = [{ key: '规格', value: '默认', price: 1, stock: 0 }]
      }
    }
  } finally {
    loading.value = false
  }
}

function buildSkus(): SkuPayload[] {
  return form.skus.map((sku) => ({
    specs: sku.value.trim() ? JSON.stringify({ [sku.key.trim() || '规格']: sku.value.trim() }) : '',
    price: sku.price,
    stock: sku.stock
  }))
}

function validateSkus() {
  if (!form.skus.length) {
    ElMessage.warning('至少需要一个 SKU')
    return false
  }
  for (const sku of form.skus) {
    if (!sku.value.trim()) {
      ElMessage.warning('请填写每个规格的规格值')
      return false
    }
    if (!sku.price || sku.price < 0.01) {
      ElMessage.warning('SKU 价格必须大于 0')
      return false
    }
    if (sku.stock === undefined || sku.stock < 0) {
      ElMessage.warning('SKU 库存不能为负数')
      return false
    }
  }
  return true
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid || !validateSkus()) return

  const payload: ProductPayload = {
    categoryId: form.categoryId as number,
    name: form.name,
    subtitle: form.subtitle || undefined,
    mainImage: form.mainImage || undefined,
    detail: form.detail || undefined,
    status: form.status,
    skus: buildSkus()
  }

  submitting.value = true
  try {
    if (isEdit.value) {
      await updateProduct(Number(route.params.id), payload)
      ElMessage.success('商品已更新')
    } else {
      await createProduct(payload)
      ElMessage.success('商品已发布')
    }
    router.push('/merchant/products')
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.edit-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
  max-width: 1000px;
}

.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.page-head h2 {
  font-size: 22px;
  margin-bottom: 6px;
}

.page-head p {
  font-size: 13px;
}

.form-card {
  padding: 26px 28px 8px;
}

.w-full {
  width: 100%;
}

.sku-card {
  padding: 22px 28px 26px;
}

.sku-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.sku-head h3 {
  font-size: 16px;
  margin-bottom: 6px;
}

.small {
  font-size: 12px;
}

.sku-table {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sku-row {
  display: grid;
  grid-template-columns: 140px 1fr 140px 120px 60px;
  gap: 12px;
  align-items: center;
}

.sku-row-head {
  font-size: 12px;
  color: var(--muted);
  padding: 0 2px;
}

.num {
  width: 100%;
}

.footer-bar {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding-bottom: 10px;
}

@media (max-width: 860px) {
  .sku-row {
    grid-template-columns: 1fr 1fr;
  }

  .sku-row-head {
    display: none;
  }
}
</style>
