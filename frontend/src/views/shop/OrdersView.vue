<template>
  <div v-loading="loading" class="page container">
    <div class="head">
      <h1>我的订单</h1>
      <span class="muted">共 {{ total }} 笔</span>
    </div>

    <el-tabs v-model="activeStatus" class="tabs" @tab-change="onTabChange">
      <el-tab-pane label="全部" name="ALL" />
      <el-tab-pane label="待支付" name="PENDING_PAYMENT" />
      <el-tab-pane label="待发货" name="PENDING_SHIPMENT" />
      <el-tab-pane label="待收货" name="PENDING_RECEIPT" />
      <el-tab-pane label="已完成" name="COMPLETED" />
      <el-tab-pane label="已取消" name="CANCELLED" />
    </el-tabs>

    <template v-if="orders.length">
      <article v-for="order in orders" :key="order.id" class="docket">
        <header class="docket-head">
          <span class="store-badge">店</span>
          <span class="store-name">{{ order.storeName }}</span>
          <span class="muted small mono">订单号 {{ order.orderNo }}</span>
          <span class="stamp head-stamp" :class="stampClass(order.status)">
            {{ ORDER_STATUS_TEXT[order.status] }}
          </span>
        </header>

        <div class="items">
          <div v-for="item in order.items" :key="item.id" class="item">
            <div class="thumb">
              <ProductImage :src="item.productImage" :name="item.productName" />
            </div>
            <div class="item-info">
              <div class="name">{{ item.productName }}</div>
              <div class="muted small">{{ parseSpecs(item.specs) || '默认规格' }}</div>
            </div>
            <div class="muted small">¥{{ formatMoney(item.price) }} × {{ item.quantity }}</div>
            <div class="item-subtotal price">{{ formatMoney(item.subtotal) }}</div>
          </div>
        </div>

        <footer class="order-foot">
          <div class="muted small">下单时间 {{ formatDateTime(order.createdAt) }}</div>
          <div class="foot-right">
            <span class="muted small">共 {{ order.itemCount }} 件，合计</span>
            <span class="price total">{{ formatMoney(order.totalAmount) }}</span>
            <el-button link @click="router.push(`/shop/orders/${order.id}`)">详情</el-button>
            <el-button v-if="order.status === 'PENDING_PAYMENT'" size="small" @click="cancel(order)">
              取消订单
            </el-button>
            <el-button v-if="order.status === 'PENDING_PAYMENT'" size="small" type="primary" @click="openPay(order)">
              去支付
            </el-button>
            <el-button v-if="order.status === 'PENDING_RECEIPT'" size="small" type="primary" @click="confirm(order)">
              确认收货
            </el-button>
          </div>
        </footer>
      </article>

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
    </template>

    <div v-else-if="!loading" class="empty-block surface">
      <p>暂无订单</p>
      <el-button link type="primary" @click="router.push('/shop')">去逛逛</el-button>
    </div>

    <el-dialog v-model="payDialog" title="模拟支付" width="420px">
      <template v-if="payingOrder">
        <p class="pay-amount">应付金额 <span class="price">{{ formatMoney(payingOrder.totalAmount) }}</span></p>
        <p class="muted small">这是练手项目的模拟支付，你可以选择支付成功或失败来体验状态流转。</p>
      </template>
      <template #footer>
        <el-button @click="simulatePay(false)">模拟支付失败</el-button>
        <el-button type="primary" @click="simulatePay(true)">模拟支付成功</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import ProductImage from '@/components/common/ProductImage.vue'
import { cancelOrder, confirmOrder, myOrders, payOrder } from '@/api/order'
import { formatDateTime, formatMoney, ORDER_STATUS_TEXT, parseSpecs } from '@/utils/format'
import type { Order } from '@/types'

const router = useRouter()

const orders = ref<Order[]>([])
const loading = ref(false)
const total = ref(0)
const current = ref(1)
const pageSize = 5
const activeStatus = ref('ALL')
const payDialog = ref(false)
const payingOrder = ref<Order | null>(null)

const STAMP_CLASS: Record<string, string> = {
  PENDING_PAYMENT: 'stamp--pay',
  PENDING_SHIPMENT: 'stamp--ship',
  PENDING_RECEIPT: 'stamp--recv',
  COMPLETED: 'stamp--done',
  CANCELLED: 'stamp--cancel'
}

function stampClass(status: string) {
  return STAMP_CLASS[status] || 'stamp--cancel'
}

async function load() {
  loading.value = true
  try {
    const result = await myOrders({
      status: activeStatus.value === 'ALL' ? undefined : activeStatus.value,
      current: current.value,
      size: pageSize
    })
    orders.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

function onTabChange() {
  current.value = 1
  load()
}

function onPage(page: number) {
  current.value = page
  load()
}

function openPay(order: Order) {
  payingOrder.value = order
  payDialog.value = true
}

async function simulatePay(success: boolean) {
  if (!payingOrder.value) return
  const result = await payOrder(payingOrder.value.id, success)
  payDialog.value = false
  if (result.success) {
    ElMessage.success('支付成功')
  } else {
    ElMessage.warning(result.message)
  }
  load()
}

async function cancel(order: Order) {
  await ElMessageBox.confirm('确定取消该订单吗？取消后库存将释放。', '取消订单', {
    type: 'warning',
    confirmButtonText: '取消订单',
    cancelButtonText: '再想想'
  })
  await cancelOrder(order.id)
  ElMessage.success('订单已取消')
  load()
}

async function confirm(order: Order) {
  await ElMessageBox.confirm('确认已收到商品？', '确认收货', {
    confirmButtonText: '确认收货',
    cancelButtonText: '取消'
  })
  await confirmOrder(order.id)
  ElMessage.success('已确认收货')
  load()
}

onMounted(load)
</script>

<style scoped>
.head {
  display: flex;
  align-items: baseline;
  gap: 14px;
  margin-bottom: 8px;
}

.head h1 {
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 700;
}

.tabs {
  margin-bottom: 18px;
}

.tabs :deep(.el-tabs__item) {
  color: var(--ink-2);
  font-size: 14px;
}

.tabs :deep(.el-tabs__item.is-active) {
  color: var(--indigo);
}

.tabs :deep(.el-tabs__active-bar) {
  background-color: var(--indigo);
}

.tabs :deep(.el-tabs__nav-wrap::after) {
  background-color: var(--line);
  height: 1px;
}

.docket {
  margin-bottom: 16px;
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

.head-stamp {
  margin-left: auto;
}

.small {
  font-size: 12px;
}

.items {
  padding: 4px 22px;
}

.item {
  display: grid;
  grid-template-columns: 64px 1fr 150px 100px;
  align-items: center;
  gap: 14px;
  padding: 12px 0;
  border-bottom: 1px dashed var(--line);
}

.item:last-child {
  border-bottom: none;
}

.thumb {
  width: 64px;
  height: 64px;
  border-radius: 8px;
  overflow: hidden;
  background: #eef0e9;
  border: 1px solid var(--line);
}

.item-info {
  min-width: 0;
}

.name {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-subtotal {
  text-align: right;
  font-size: 15px;
}

.order-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 22px;
  border-top: 1px solid var(--line);
  flex-wrap: wrap;
}

.foot-right {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-left: auto;
}

.total {
  font-size: 20px;
  margin-right: 4px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}

.pay-amount {
  font-size: 16px;
  margin-bottom: 8px;
}

.pay-amount .price {
  font-size: 26px;
}

@media (max-width: 720px) {
  .item {
    grid-template-columns: 56px 1fr;
  }

  .thumb {
    width: 56px;
    height: 56px;
  }

  .item > .muted.small,
  .item-subtotal {
    display: none;
  }
}
</style>
