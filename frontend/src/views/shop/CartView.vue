<template>
  <div v-loading="loading" class="page container">
    <div class="head">
      <h1>购物车</h1>
      <span class="muted">{{ itemCount }} 件商品</span>
    </div>

    <template v-if="groups.length">
      <section v-for="group in groups" :key="group.storeId" class="docket">
        <div class="docket-head">
          <span class="store-badge">店</span>
          <span class="store-name">{{ group.storeName }}</span>
        </div>

        <div class="row row-head">
          <span></span>
          <span></span>
          <span class="muted">商品</span>
          <span class="muted right">单价</span>
          <span class="muted center">数量</span>
          <span class="muted right">小计</span>
          <span></span>
        </div>

        <div v-for="item in group.items" :key="item.id" class="row" :class="{ unavailable: !item.available }">
          <el-checkbox
            :model-value="item.checked === 1"
            :disabled="!item.available"
            @change="(value: string | number | boolean) => toggle(item, Boolean(value))"
          />

          <div class="thumb" @click="router.push(`/shop/product/${item.productId}`)">
            <ProductImage :src="item.productImage" :name="item.productName" />
          </div>

          <div class="info">
            <div class="name">{{ item.productName }}</div>
            <div class="muted specs">{{ parseSpecs(item.specs) || '默认规格' }}</div>
            <el-tag v-if="!item.available" size="small" type="danger" effect="plain">已失效</el-tag>
          </div>

          <div class="unit">{{ formatMoney(item.price) }}</div>

          <div class="center">
            <el-input-number
              :model-value="item.quantity"
              :min="1"
              :max="Math.max(item.stock, 1)"
              size="small"
              @change="(value: number | undefined) => changeQuantity(item, value)"
            />
          </div>

          <div class="price subtotal">{{ formatMoney(item.price * item.quantity) }}</div>

          <el-button link type="danger" @click="remove(item)">删除</el-button>
        </div>
      </section>

      <div class="bar surface">
        <el-checkbox :model-value="allChecked" @change="toggleAll">全选</el-checkbox>
        <div class="total">
          已选 <b>{{ checkedCount }}</b> 件，合计
          <span class="price amount">{{ formatMoney(total) }}</span>
        </div>
        <el-button type="primary" size="large" :disabled="checkedCount === 0" @click="checkout">
          去结算
        </el-button>
      </div>
    </template>

    <div v-else-if="!loading" class="empty-block surface">
      <p>购物车还是空的</p>
      <router-link to="/shop"><el-button type="primary" plain>去逛逛</el-button></router-link>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import ProductImage from '@/components/common/ProductImage.vue'
import { getCart, removeCartItem, updateCartItem } from '@/api/cart'
import { useCartStore } from '@/stores/cart'
import { formatMoney, parseSpecs } from '@/utils/format'
import type { CartGroup, CartItem } from '@/types'

const router = useRouter()
const cart = useCartStore()
const groups = ref<CartGroup[]>([])
const loading = ref(false)

const allItems = computed(() => groups.value.flatMap((group) => group.items))
const itemCount = computed(() => allItems.value.reduce((sum, item) => sum + item.quantity, 0))
const checkedItems = computed(() => allItems.value.filter((item) => item.checked === 1 && item.available))
const checkedCount = computed(() => checkedItems.value.reduce((sum, item) => sum + item.quantity, 0))
const total = computed(() => checkedItems.value.reduce((sum, item) => sum + item.price * item.quantity, 0))
const allChecked = computed(
  () => allItems.value.length > 0 && allItems.value.every((item) => item.checked === 1 || !item.available)
)

async function load() {
  loading.value = true
  try {
    groups.value = await getCart()
    cart.setCount(itemCount.value)
  } finally {
    loading.value = false
  }
}

async function toggle(item: CartItem, checked: boolean) {
  await updateCartItem(item.id, { checked: checked ? 1 : 0 })
  item.checked = checked ? 1 : 0
}

async function changeQuantity(item: CartItem, value?: number) {
  if (!value) return
  try {
    await updateCartItem(item.id, { quantity: value })
    item.quantity = value
    cart.setCount(itemCount.value)
  } catch {
    load()
  }
}

async function remove(item: CartItem) {
  await ElMessageBox.confirm(`确定从购物车移除「${item.productName}」吗？`, '移除商品', {
    type: 'warning',
    confirmButtonText: '移除',
    cancelButtonText: '取消'
  })
  await removeCartItem(item.id)
  ElMessage.success('已移除')
  load()
}

async function toggleAll(value: string | number | boolean) {
  const target = Boolean(value) ? 1 : 0
  const changed = allItems.value.filter((item) => item.available && item.checked !== target)
  await Promise.all(changed.map((item) => updateCartItem(item.id, { checked: target })))
  changed.forEach((item) => {
    item.checked = target
  })
}

function checkout() {
  router.push('/shop/checkout')
}

onMounted(load)
</script>

<style scoped>
.head {
  display: flex;
  align-items: baseline;
  gap: 14px;
  margin-bottom: 20px;
}

.head h1 {
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 700;
}

.docket {
  margin-bottom: 18px;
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

.row {
  display: grid;
  grid-template-columns: 28px 84px 1fr 110px 130px 110px 60px;
  align-items: center;
  gap: 16px;
  padding: 16px 22px;
  border-bottom: 1px solid var(--line);
}

.row:last-child {
  border-bottom: none;
}

.row-head {
  padding: 9px 22px;
  font-size: 12px;
  border-bottom: 1px solid var(--line);
  background: #fafaf7;
}

.right {
  text-align: right;
}

.center {
  text-align: center;
}

.row.unavailable {
  opacity: 0.6;
}

.thumb {
  width: 84px;
  height: 84px;
  border-radius: 8px;
  overflow: hidden;
  background: #eef0e9;
  border: 1px solid var(--line);
  cursor: pointer;
}

.info {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.name {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.specs {
  font-size: 12px;
}

.unit {
  color: var(--ink-2);
  font-weight: 500;
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.subtotal {
  text-align: right;
  font-size: 17px;
}

.bar {
  position: sticky;
  bottom: 16px;
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 16px 22px;
  margin-top: 20px;
  border-color: var(--line-strong);
}

.total {
  margin-left: auto;
  font-size: 14px;
  color: var(--ink-2);
}

.total b {
  color: var(--ink);
}

.amount {
  font-size: 24px;
  margin-left: 4px;
}

@media (max-width: 900px) {
  .row {
    grid-template-columns: 24px 64px 1fr;
    grid-auto-rows: auto;
    row-gap: 8px;
  }

  .row-head {
    display: none;
  }

  .thumb {
    width: 64px;
    height: 64px;
  }

  .unit,
  .subtotal {
    display: none;
  }
}
</style>
