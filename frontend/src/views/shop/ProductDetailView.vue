<template>
  <div class="page container">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/shop' }">全部商品</el-breadcrumb-item>
      <el-breadcrumb-item v-if="product?.categoryName">{{ product.categoryName }}</el-breadcrumb-item>
      <el-breadcrumb-item>{{ product?.name || '商品详情' }}</el-breadcrumb-item>
    </el-breadcrumb>

    <div v-loading="loading" class="detail surface" v-if="product">
      <div class="gallery">
        <ProductImage :src="product.mainImage" :name="product.name" />
      </div>

      <div class="info">
        <div class="store-line">
          <span class="store-badge">店</span>
          <span class="store-name">{{ product.storeName }}</span>
          <span class="muted sales">已售 {{ product.sales }} 件</span>
        </div>
        <h1>{{ product.name }}</h1>
        <p class="subtitle">{{ product.subtitle }}</p>

        <div class="price-box">
          <div class="price-main">
            <span v-if="selectedSku" class="price big">{{ formatMoney(selectedSku.price) }}</span>
            <span v-else class="price big">{{ formatMoney(product.minPrice) }}</span>
            <span v-if="!selectedSku && Number(product.maxPrice) > Number(product.minPrice)" class="muted range">
              ~ {{ formatMoney(product.maxPrice) }}
            </span>
          </div>
          <span class="stock" :class="{ low: currentStock <= 10 }">
            {{ currentStock > 0 ? `库存 ${currentStock}` : '暂时缺货' }}
          </span>
        </div>

        <div class="sku-block">
          <div class="sku-title">选择规格</div>
          <div class="sku-options">
            <button
              v-for="sku in product.skus"
              :key="sku.id"
              type="button"
              class="sku-option"
              :class="{ active: selectedSkuId === sku.id, disabled: sku.stock <= 0 }"
              :disabled="sku.stock <= 0"
              @click="selectedSkuId = sku.id"
            >
              <span>{{ parseSpecs(sku.specs) || '默认规格' }}</span>
              <em>¥{{ formatMoney(sku.price) }}</em>
            </button>
          </div>
        </div>

        <div class="quantity-row">
          <span class="sku-title">购买数量</span>
          <el-input-number v-model="quantity" :min="1" :max="Math.max(currentStock, 1)" :disabled="currentStock <= 0" />
        </div>

        <div class="actions">
          <el-button size="large" type="primary" :disabled="!canBuy" :loading="adding" @click="addAndGo(false)">
            <el-icon><ShoppingCart /></el-icon>
            加入购物车
          </el-button>
          <el-button size="large" class="buy-now" :disabled="!canBuy" @click="addAndGo(true)">立即购买</el-button>
        </div>

        <div class="store-card">
          <span class="store-card-badge">店</span>
          <div>
            <div class="store-card-name">{{ product.storeName }}</div>
            <div class="muted small">由该商家发货并提供售后</div>
          </div>
        </div>
      </div>
    </div>

    <div v-if="product" class="detail-body surface">
      <div class="section-title">商品详情</div>
      <div class="rich" v-html="product.detail || '<p>暂无详情</p>'"></div>
    </div>

    <div v-if="!loading && !product" class="empty-block">商品不存在或已下架</div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ShoppingCart } from '@element-plus/icons-vue'
import ProductImage from '@/components/common/ProductImage.vue'
import { getProduct } from '@/api/product'
import { addToCart, getCart, updateCartItem } from '@/api/cart'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'
import { formatMoney, parseSpecs } from '@/utils/format'
import type { Product } from '@/types'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()

const product = ref<Product | null>(null)
const loading = ref(false)
const adding = ref(false)
const selectedSkuId = ref<number | null>(null)
const quantity = ref(1)

const selectedSku = computed(() =>
  product.value?.skus?.find((sku) => sku.id === selectedSkuId.value) ?? null
)
const currentStock = computed(() => selectedSku.value?.stock ?? 0)
const canBuy = computed(() => !!selectedSku.value && currentStock.value > 0)

async function load() {
  loading.value = true
  try {
    const data = await getProduct(Number(route.params.id))
    product.value = data
    const firstAvailable = data.skus?.find((sku) => sku.stock > 0) ?? data.skus?.[0]
    selectedSkuId.value = firstAvailable?.id ?? null
  } finally {
    loading.value = false
  }
}

function ensureLogin() {
  if (!auth.isLoggedIn) {
    ElMessage.warning('请先登录')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return false
  }
  return true
}

async function addAndGo(buyNow: boolean) {
  if (!ensureLogin() || !selectedSku.value) return
  const skuId = selectedSku.value.id
  adding.value = true
  try {
    if (!buyNow) {
      await addToCart(skuId, quantity.value)
      await cart.refresh()
      ElMessage.success(
        cart.count > 0 ? `已加入购物车，购物车中共 ${cart.count} 件商品` : '已加入购物车'
      )
      return
    }

    // 立即购买：只结算当前 SKU，数量以本次选择为准，不受购物车已有数量影响
    let item = (await getCart())
      .flatMap((group) => group.items)
      .find((row) => row.skuId === skuId)
    if (item) {
      if (item.quantity !== quantity.value) {
        await updateCartItem(item.id, { quantity: quantity.value })
      }
    } else {
      await addToCart(skuId, quantity.value)
      item = (await getCart())
        .flatMap((group) => group.items)
        .find((row) => row.skuId === skuId)
    }

    if (!item) {
      ElMessage.warning('未找到购物车条目，请重试')
      return
    }
    router.push({ path: '/shop/checkout', query: { itemId: String(item.id), buyNow: '1' } })
  } finally {
    adding.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.crumb {
  margin-bottom: 16px;
}

.crumb :deep(.el-breadcrumb__inner) {
  color: var(--muted);
  font-weight: 400;
}

.crumb :deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
  color: var(--ink);
}

.detail {
  display: grid;
  grid-template-columns: 460px 1fr;
  gap: 40px;
  padding: 28px;
}

.gallery {
  aspect-ratio: 1 / 1;
  border-radius: var(--radius);
  overflow: hidden;
  background: #eef0e9;
  border: 1px solid var(--line);
}

.info {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-top: 2px;
}

.store-line {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
}

.store-badge {
  width: 20px;
  height: 20px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--indigo);
  color: var(--indigo);
  font-family: var(--font-display);
  font-size: 12px;
  border-radius: 4px;
  flex-shrink: 0;
}

.store-name {
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 15px;
  color: var(--ink);
}

.sales {
  margin-left: auto;
}

.info h1 {
  font-family: var(--font-display);
  font-size: 28px;
  line-height: 1.3;
  font-weight: 700;
  color: var(--ink);
}

.subtitle {
  color: var(--muted);
  font-size: 14px;
}

.price-box {
  display: flex;
  align-items: baseline;
  gap: 12px;
  padding: 14px 18px;
  border-radius: 8px;
  background: var(--cinnabar-soft);
  border-left: 3px solid var(--cinnabar);
}

.price-main {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.price.big {
  font-size: 30px;
  font-weight: 700;
}

.range {
  font-size: 13px;
}

.stock {
  margin-left: auto;
  font-size: 13px;
  color: var(--muted);
}

.stock.low {
  color: var(--cinnabar-deep);
}

.sku-title {
  font-size: 13px;
  color: var(--muted);
  margin-bottom: 9px;
}

.sku-options {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.sku-option {
  cursor: pointer;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 8px;
  padding: 10px 14px;
  font-size: 13px;
  color: var(--ink-2);
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 108px;
  text-align: left;
  transition: border-color 0.15s ease, background 0.15s ease;
}

.sku-option em {
  font-style: normal;
  color: var(--cinnabar);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.sku-option:hover:not(.disabled) {
  border-color: var(--line-strong);
}

.sku-option.active {
  border-color: var(--indigo);
  background: var(--indigo-soft);
  color: var(--ink);
}

.sku-option.disabled {
  cursor: not-allowed;
  opacity: 0.45;
  text-decoration: line-through;
}

.quantity-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding-top: 4px;
}

.quantity-row .sku-title {
  margin-bottom: 0;
}

.actions {
  display: flex;
  gap: 14px;
  padding-top: 8px;
}

.actions .el-button {
  flex: 1;
  max-width: 220px;
  margin-left: 0;
}

.buy-now {
  background: var(--surface);
  border-color: var(--indigo);
  color: var(--indigo);
}

.buy-now:hover {
  background: var(--indigo-soft);
  border-color: var(--indigo);
  color: var(--indigo);
}

.store-card {
  margin-top: auto;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fafaf7;
  font-size: 14px;
}

.store-card-badge {
  width: 30px;
  height: 30px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--indigo);
  color: #fff;
  font-family: var(--font-display);
  font-size: 16px;
  border-radius: 6px;
  flex-shrink: 0;
}

.store-card-name {
  font-family: var(--font-display);
  font-weight: 700;
}

.small {
  font-size: 12px;
}

.detail-body {
  margin-top: 20px;
  padding: 24px 28px 32px;
}

.section-title {
  font-family: var(--font-display);
  font-size: 17px;
  font-weight: 700;
  padding-bottom: 14px;
  margin-bottom: 18px;
  border-bottom: 1px solid var(--line);
}

.rich {
  line-height: 1.9;
  color: var(--ink-2);
  font-size: 14px;
}

@media (max-width: 900px) {
  .detail {
    grid-template-columns: 1fr;
    gap: 22px;
  }
}
</style>
