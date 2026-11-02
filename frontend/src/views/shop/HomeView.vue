<template>
  <div class="page container">
    <section class="hero">
      <div class="hero-copy">
        <h1 class="hero-title">好物，来自<br />每一家好店</h1>
        <p class="hero-sub">数码、服饰、家居 —— 独立商家各自经营、各自发货，一个账号逛遍全城。</p>
        <p class="hero-meta">在售 {{ total }} 件商品，{{ categories.length }} 个分类，多家店铺。</p>
      </div>
      <span class="hero-seal" aria-hidden="true"><span>市</span><span>集</span></span>
    </section>

    <section class="filters">
      <div class="category-row">
        <button
          type="button"
          class="cat"
          :class="{ on: categoryId === undefined }"
          @click="selectCategory(undefined)"
        >
          全部
        </button>
        <button
          v-for="category in categories"
          :key="category.id"
          type="button"
          class="cat"
          :class="{ on: categoryId === category.id }"
          @click="selectCategory(category.id)"
        >
          {{ category.name }}
        </button>
      </div>

      <div class="toolbar">
        <div class="sort">
          <span class="label">排序</span>
          <el-radio-group v-model="sort" size="small" @change="reload">
            <el-radio-button value="latest">最新</el-radio-button>
            <el-radio-button value="sales">销量</el-radio-button>
            <el-radio-button value="priceAsc">价格升</el-radio-button>
            <el-radio-button value="priceDesc">价格降</el-radio-button>
          </el-radio-group>
        </div>
        <div class="price-filter">
          <span class="label">价格</span>
          <el-input-number v-model="minPrice" :min="0" :controls="false" placeholder="最低" size="small" />
          <span class="dash">—</span>
          <el-input-number v-model="maxPrice" :min="0" :controls="false" placeholder="最高" size="small" />
          <el-button size="small" type="primary" @click="applyPrice">筛选</el-button>
          <el-button size="small" link @click="resetFilters">重置</el-button>
        </div>
      </div>
    </section>

    <div class="result-bar">
      <span v-if="keyword" class="keyword">搜索“{{ keyword }}”</span>
      <span class="muted">共 {{ total }} 件商品</span>
    </div>

    <div v-loading="loading" class="grid">
      <router-link
        v-for="product in products"
        :key="product.id"
        :to="`/shop/product/${product.id}`"
        class="card"
      >
        <div class="card-img">
          <ProductImage :src="product.mainImage" :name="product.name" />
        </div>
        <div class="card-body">
          <h3 class="name">{{ product.name }}</h3>
          <p class="subtitle">{{ product.subtitle }}</p>
          <div class="price-row">
            <span class="price">{{ priceText(product) }}</span>
            <span class="sales">已售 {{ product.sales }}</span>
          </div>
          <div class="store">
            <span class="store-badge">店</span>
            <span class="store-name">{{ product.storeName }}</span>
          </div>
        </div>
      </router-link>
    </div>

    <div v-if="!loading && products.length === 0" class="empty-block">
      <p>没有找到匹配的商品</p>
      <el-button link type="primary" @click="resetFilters">清除筛选条件</el-button>
    </div>

    <div v-if="total > pageSize" class="pager">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="pageSize"
        :current-page="current"
        @current-change="onPage"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import ProductImage from '@/components/common/ProductImage.vue'
import { listCategories } from '@/api/category'
import { searchProducts } from '@/api/product'
import { formatMoney } from '@/utils/format'
import type { Category, Product } from '@/types'

const route = useRoute()

const categories = ref<Category[]>([])
const products = ref<Product[]>([])
const loading = ref(false)
const total = ref(0)
const current = ref(1)
const pageSize = 12
const sort = ref<'latest' | 'sales' | 'priceAsc' | 'priceDesc'>('latest')
const categoryId = ref<number | undefined>()
const minPrice = ref<number | undefined>()
const maxPrice = ref<number | undefined>()
const appliedMin = ref<number | undefined>()
const appliedMax = ref<number | undefined>()

const keyword = computed(() => (typeof route.query.keyword === 'string' ? route.query.keyword : ''))

function priceText(product: Product) {
  const min = formatMoney(product.minPrice)
  if (product.maxPrice && Number(product.maxPrice) > Number(product.minPrice)) {
    return `${min} - ${formatMoney(product.maxPrice)}`
  }
  return min
}

async function load() {
  loading.value = true
  try {
    const result = await searchProducts({
      keyword: keyword.value || undefined,
      categoryId: categoryId.value,
      minPrice: appliedMin.value,
      maxPrice: appliedMax.value,
      sort: sort.value,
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

function selectCategory(id?: number) {
  categoryId.value = id
  reload()
}

function applyPrice() {
  appliedMin.value = minPrice.value
  appliedMax.value = maxPrice.value
  reload()
}

function resetFilters() {
  categoryId.value = undefined
  minPrice.value = undefined
  maxPrice.value = undefined
  appliedMin.value = undefined
  appliedMax.value = undefined
  sort.value = 'latest'
  reload()
}

function onPage(page: number) {
  current.value = page
  load()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

watch(keyword, reload)

onMounted(async () => {
  categories.value = await listCategories()
  load()
})
</script>

<style scoped>
.hero {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  padding: 52px 8px 44px;
  border-bottom: 1px solid var(--line);
  margin-bottom: 24px;
  overflow: hidden;
}

.hero-title {
  font-family: var(--font-display);
  font-size: 44px;
  line-height: 1.18;
  letter-spacing: 2px;
  font-weight: 700;
  color: var(--ink);
}

.hero-sub {
  margin-top: 18px;
  color: var(--ink-2);
  font-size: 15px;
  max-width: 460px;
  line-height: 1.8;
}

.hero-meta {
  margin-top: 16px;
  font-size: 13px;
  color: var(--muted);
}

.hero-seal {
  flex-shrink: 0;
  width: 120px;
  height: 120px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  background: var(--cinnabar);
  color: #fff;
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 40px;
  line-height: 1.05;
  border-radius: 12px;
  transform: rotate(-4deg);
  box-shadow:
    inset 0 0 0 2px rgba(255, 255, 255, 0.22),
    inset 0 0 22px rgba(0, 0, 0, 0.18);
  user-select: none;
}

.filters {
  border-bottom: 1px solid var(--line);
  margin-bottom: 18px;
  padding-bottom: 4px;
}

.category-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.cat {
  appearance: none;
  background: none;
  border: none;
  cursor: pointer;
  font-size: 14px;
  color: var(--ink-2);
  padding: 8px 12px;
  border-bottom: 2px solid transparent;
  margin-bottom: -1px;
  transition: color 0.15s ease;
}

.cat:hover {
  color: var(--indigo);
}

.cat.on {
  color: var(--indigo);
  font-weight: 600;
  border-bottom-color: var(--indigo);
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 12px 0;
}

.sort,
.price-filter {
  display: flex;
  align-items: center;
  gap: 10px;
}

.label {
  font-size: 13px;
  color: var(--muted);
}

.dash {
  color: var(--muted);
}

.price-filter :deep(.el-input-number) {
  width: 88px;
}

.sort :deep(.el-radio-button__inner) {
  box-shadow: 0 0 0 1px var(--line) inset;
  color: var(--ink-2);
}

.sort :deep(.el-radio-button:first-child .el-radio-button__inner) {
  border-radius: 6px 0 0 6px;
}

.sort :deep(.el-radio-button:last-child .el-radio-button__inner) {
  border-radius: 0 6px 6px 0;
}

.result-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  margin: 4px 2px 18px;
}

.keyword {
  font-weight: 600;
  color: var(--ink);
}

.grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
  min-height: 200px;
}

.card {
  display: flex;
  flex-direction: column;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius);
  overflow: hidden;
  transition: border-color 0.15s ease;
}

.card:hover {
  border-color: var(--line-strong);
}

.card:hover .name {
  color: var(--indigo);
}

.card-img {
  aspect-ratio: 1 / 1;
  background: #eef0e9;
  border-bottom: 1px solid var(--line);
}

.card-body {
  padding: 14px 16px 16px;
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.name {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.15s ease;
}

.subtitle {
  font-size: 12px;
  color: var(--muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  min-height: 16px;
}

.price-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: 2px;
}

.price {
  font-size: 18px;
}

.sales {
  font-size: 12px;
  color: var(--muted);
}

.store {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12px;
  color: var(--muted);
  padding-top: 9px;
  border-top: 1px solid var(--line);
}

.store-badge {
  width: 17px;
  height: 17px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--indigo);
  color: var(--indigo);
  font-family: var(--font-display);
  font-size: 11px;
  border-radius: 3px;
  flex-shrink: 0;
}

.store-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 28px;
}

@media (max-width: 1000px) {
  .grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .hero {
    flex-direction: column;
    align-items: flex-start;
    padding: 36px 4px 32px;
  }

  .hero-title {
    font-size: 34px;
  }

  .hero-seal {
    width: 88px;
    height: 88px;
    font-size: 30px;
    position: absolute;
    right: 8px;
    bottom: 24px;
    opacity: 0.9;
  }

  .grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px;
  }
}
</style>
