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
      <span class="muted hint">共 {{ total }} 件商品</span>
    </section>

    <section class="panel table-card">
      <el-table v-loading="loading" :data="products" empty-text="暂无商品">
        <el-table-column label="商品" min-width="280">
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
        <el-table-column prop="storeName" label="店铺" width="150" show-overflow-tooltip />
        <el-table-column prop="categoryName" label="分类" width="110" />
        <el-table-column label="价格" width="140">
          <template #default="{ row }">
            <span class="price">{{ priceText(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="totalStock" label="库存" width="80" align="center" />
        <el-table-column prop="sales" label="销量" width="80" align="center" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTag(row.status)" effect="light">
              {{ PRODUCT_STATUS_TEXT[row.status] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'ON_SALE'" link type="danger" @click="offSale(row)">强制下架</el-button>
            <span v-else class="muted small">—</span>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import ProductImage from '@/components/common/ProductImage.vue'
import { adminOffSale, adminProducts } from '@/api/product'
import { formatMoney, PRODUCT_STATUS_TEXT } from '@/utils/format'
import type { Product } from '@/types'

const products = ref<Product[]>([])
const loading = ref(false)
const total = ref(0)
const current = ref(1)
const pageSize = 10
const keyword = ref('')
const status = ref('')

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
    const result = await adminProducts({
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

async function offSale(product: Product) {
  await ElMessageBox.confirm(`确定强制下架「${product.name}」吗？`, '强制下架', {
    type: 'warning',
    confirmButtonText: '下架',
    cancelButtonText: '取消'
  })
  await adminOffSale(product.id)
  ElMessage.success('已强制下架')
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

.hint {
  font-size: 13px;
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

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
