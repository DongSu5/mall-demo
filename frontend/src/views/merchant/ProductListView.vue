<template>
  <div class="product-page">
    <section class="panel toolbar">
      <div class="filters">
        <el-input
          v-model="keyword"
          placeholder="搜索商品名称"
          clearable
          class="search"
          @keyup.enter="reload"
          @clear="reload"
        />
        <el-select v-model="status" placeholder="全部状态" clearable class="status-select" @change="reload">
          <el-option label="在售" value="ON_SALE" />
          <el-option label="已下架" value="OFF_SALE" />
          <el-option label="草稿" value="DRAFT" />
        </el-select>
        <el-button type="primary" @click="reload">查询</el-button>
      </div>
      <el-button type="primary" @click="router.push('/merchant/products/new')">
        <el-icon><Plus /></el-icon>
        发布商品
      </el-button>
    </section>

    <section class="panel table-card">
      <el-table v-loading="loading" :data="products" empty-text="还没有商品，先发布一个吧" row-key="id">
        <el-table-column label="商品" min-width="300">
          <template #default="{ row }">
            <div class="product-cell">
              <div class="thumb">
                <ProductImage :src="row.mainImage" :name="row.name" />
              </div>
              <div class="info">
                <div class="name">{{ row.name }}</div>
                <div class="muted small">{{ row.subtitle || '暂无副标题' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="categoryName" label="分类" width="110" />
        <el-table-column label="价格" width="150">
          <template #default="{ row }">
            <span class="price">{{ priceText(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="库存" width="90" align="center">
          <template #default="{ row }">
            <span :class="{ low: row.totalStock <= 10 }">{{ row.totalStock ?? 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="sales" label="销量" width="80" align="center" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTag(row.status)" effect="light">
              {{ PRODUCT_STATUS_TEXT[row.status] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/merchant/products/${row.id}/edit`)">编辑</el-button>
            <el-button link type="primary" @click="toggleStatus(row)">
              {{ row.status === 'ON_SALE' ? '下架' : '上架' }}
            </el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="total > pageSize" class="pager">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="total"
          :page-size="pageSize"
          :current-page="current"
          @current-change="onPage"
        />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import ProductImage from '@/components/common/ProductImage.vue'
import { deleteProduct, merchantProducts, updateProductStatus } from '@/api/product'
import { formatMoney, PRODUCT_STATUS_TEXT } from '@/utils/format'
import type { Product, ProductStatus } from '@/types'

const router = useRouter()

const products = ref<Product[]>([])
const loading = ref(false)
const total = ref(0)
const current = ref(1)
const pageSize = 10
const keyword = ref('')
const status = ref<string>('')

function priceText(product: Product) {
  const min = formatMoney(product.minPrice)
  if (product.maxPrice && Number(product.maxPrice) > Number(product.minPrice)) {
    return `${min} ~ ${formatMoney(product.maxPrice)}`
  }
  return min
}

function statusTag(value: string) {
  if (value === 'ON_SALE') return 'success'
  if (value === 'OFF_SALE') return 'info'
  return 'warning'
}

async function load() {
  loading.value = true
  try {
    const result = await merchantProducts({
      keyword: keyword.value || undefined,
      status: status.value || undefined,
      current: current.value,
      size: pageSize
    })
    products.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

function reload() {
  current.value = 1
  load()
}

function onPage(page: number) {
  current.value = page
  load()
}

async function toggleStatus(product: Product) {
  const next: ProductStatus = product.status === 'ON_SALE' ? 'OFF_SALE' : 'ON_SALE'
  const action = next === 'ON_SALE' ? '上架' : '下架'
  await ElMessageBox.confirm(`确定${action}「${product.name}」吗？`, `${action}商品`, {
    type: 'warning',
    confirmButtonText: action,
    cancelButtonText: '取消'
  })
  await updateProductStatus(product.id, next)
  ElMessage.success(`已${action}`)
  load()
}

async function remove(product: Product) {
  await ElMessageBox.confirm(`确定删除「${product.name}」吗？删除后不可恢复。`, '删除商品', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    confirmButtonClass: 'el-button--danger'
  })
  await deleteProduct(product.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.product-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 20px;
  flex-wrap: wrap;
}

.filters {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.search {
  width: 240px;
}

.status-select {
  width: 140px;
}

.table-card {
  padding: 8px 20px 20px;
}

.product-cell {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 6px 0;
}

.thumb {
  width: 52px;
  height: 52px;
  border-radius: 8px;
  overflow: hidden;
  background: #f2f3f5;
  flex-shrink: 0;
}

.info {
  min-width: 0;
}

.name {
  font-weight: 600;
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.small {
  font-size: 12px;
}

.low {
  color: var(--el-color-danger);
  font-weight: 600;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
