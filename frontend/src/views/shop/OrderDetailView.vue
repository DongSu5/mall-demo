<template>
  <div v-loading="loading" class="page container">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/shop' }">商城</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/shop/orders' }">我的订单</el-breadcrumb-item>
      <el-breadcrumb-item>订单详情</el-breadcrumb-item>
    </el-breadcrumb>

    <template v-if="order">
      <section class="docket status-panel">
        <div class="status-head">
          <div>
            <span class="stamp stamp-lg" :class="stampClass(order.status)">
              {{ ORDER_STATUS_TEXT[order.status] }}
            </span>
            <p class="status-tip">{{ statusTip }}</p>
          </div>
          <div class="head-actions">
            <el-button v-if="order.status === 'PENDING_PAYMENT'" @click="cancel">取消订单</el-button>
            <el-button v-if="order.status === 'PENDING_PAYMENT'" type="primary" @click="payDialog = true">
              去支付
            </el-button>
            <el-button v-if="order.status === 'PENDING_RECEIPT'" type="primary" @click="confirmReceive">
              确认收货
            </el-button>
          </div>
        </div>

        <el-alert
          v-if="order.status === 'CANCELLED'"
          title="该订单已取消，库存已释放。"
          type="info"
          :closable="false"
          show-icon
        />

        <ol v-else class="timeline">
          <li v-for="(step, i) in steps" :key="i" :class="{ done: i < activeStep }">
            <span class="node"></span>
            <span class="t-title">{{ step.title }}</span>
            <span class="t-time mono">{{ step.time ? formatDateTime(step.time) : step.wait }}</span>
          </li>
        </ol>
      </section>

      <div class="layout">
        <div class="main">
          <section class="docket block">
            <div class="block-head">
              <span class="store-badge">店</span>
              <span class="store-name">{{ order.storeName }}</span>
            </div>
            <div class="items">
              <div v-for="item in order.items" :key="item.id" class="item">
                <div class="thumb">
                  <ProductImage :src="item.productImage" :name="item.productName" />
                </div>
                <div class="item-info">
                  <router-link :to="`/shop/product/${item.productId}`" class="name">
                    {{ item.productName }}
                  </router-link>
                  <div class="muted small">{{ parseSpecs(item.specs) || '默认规格' }}</div>
                </div>
                <div class="muted">¥{{ formatMoney(item.price) }}</div>
                <div class="muted">×{{ item.quantity }}</div>
                <div class="price subtotal">{{ formatMoney(item.subtotal) }}</div>
              </div>
            </div>
            <div class="amount-row">
              <span class="muted">共 {{ order.itemCount }} 件商品</span>
              <span class="price amount">{{ formatMoney(order.totalAmount) }}</span>
            </div>
          </section>

          <section class="docket block">
            <div class="block-title">收货信息</div>
            <dl class="ledger">
              <div class="ledger-row">
                <dt>收货人</dt>
                <dd>{{ order.receiverName }}</dd>
              </div>
              <div class="ledger-row">
                <dt>手机号</dt>
                <dd>{{ order.receiverPhone }}</dd>
              </div>
              <div class="ledger-row">
                <dt>收货地址</dt>
                <dd>{{ order.receiverAddress }}</dd>
              </div>
              <div class="ledger-row">
                <dt>订单备注</dt>
                <dd>{{ order.remark || '无' }}</dd>
              </div>
            </dl>
          </section>
        </div>

        <aside class="docket block side">
          <div class="block-title">订单信息</div>
          <dl class="ledger">
            <div class="ledger-row">
              <dt>订单号</dt>
              <dd class="mono">{{ order.orderNo }}</dd>
            </div>
            <div class="ledger-row">
              <dt>订单状态</dt>
              <dd>{{ ORDER_STATUS_TEXT[order.status] }}</dd>
            </div>
            <div class="ledger-row">
              <dt>提交时间</dt>
              <dd>{{ formatDateTime(order.createdAt) }}</dd>
            </div>
            <div class="ledger-row">
              <dt>支付时间</dt>
              <dd>{{ formatDateTime(order.payTime) }}</dd>
            </div>
            <div class="ledger-row">
              <dt>发货时间</dt>
              <dd>{{ formatDateTime(order.shipTime) }}</dd>
            </div>
            <div class="ledger-row">
              <dt>收货时间</dt>
              <dd>{{ formatDateTime(order.receiveTime) }}</dd>
            </div>
            <div v-if="order.cancelTime" class="ledger-row">
              <dt>取消时间</dt>
              <dd>{{ formatDateTime(order.cancelTime) }}</dd>
            </div>
          </dl>
        </aside>
      </div>
    </template>

    <div v-else-if="!loading" class="empty-block surface">
      <p>订单不存在</p>
      <el-button link type="primary" @click="router.push('/shop/orders')">返回订单列表</el-button>
    </div>

    <el-dialog v-model="payDialog" title="模拟支付" width="420px">
      <p class="pay-amount">应付金额 <span class="price">{{ formatMoney(order?.totalAmount) }}</span></p>
      <p class="muted small">这是练手项目的模拟支付，你可以选择支付成功或失败来体验状态流转。</p>
      <template #footer>
        <el-button @click="simulatePay(false)">模拟支付失败</el-button>
        <el-button type="primary" @click="simulatePay(true)">模拟支付成功</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import ProductImage from '@/components/common/ProductImage.vue'
import { cancelOrder, confirmOrder, getOrder, payOrder } from '@/api/order'
import { formatDateTime, formatMoney, ORDER_STATUS_TEXT, parseSpecs } from '@/utils/format'
import type { Order } from '@/types'

const route = useRoute()
const router = useRouter()

const order = ref<Order | null>(null)
const loading = ref(false)
const payDialog = ref(false)

const STEP_ACTIVE: Record<string, number> = {
  PENDING_PAYMENT: 1,
  PENDING_SHIPMENT: 2,
  PENDING_RECEIPT: 3,
  COMPLETED: 4
}
const activeStep = computed(() => STEP_ACTIVE[order.value?.status ?? ''] ?? 0)

const steps = computed(() => [
  { title: '提交订单', time: order.value?.createdAt, wait: '' },
  { title: '支付成功', time: order.value?.payTime, wait: '等待支付' },
  { title: '商家发货', time: order.value?.shipTime, wait: '等待发货' },
  { title: '确认收货', time: order.value?.receiveTime, wait: '等待收货' }
])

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

const STATUS_TIP: Record<string, string> = {
  PENDING_PAYMENT: '请尽快完成支付，超时订单可能会被取消。',
  PENDING_SHIPMENT: '支付成功，等待商家发货。',
  PENDING_RECEIPT: '商家已发货，收到商品后请确认收货。',
  COMPLETED: '订单已完成，感谢你的支持。',
  CANCELLED: '该订单已取消。'
}
const statusTip = computed(() => STATUS_TIP[order.value?.status ?? ''] ?? '')

async function load() {
  loading.value = true
  try {
    order.value = await getOrder(Number(route.params.id))
  } finally {
    loading.value = false
  }
}

async function simulatePay(success: boolean) {
  if (!order.value) return
  const result = await payOrder(order.value.id, success)
  payDialog.value = false
  if (result.success) {
    ElMessage.success('支付成功')
  } else {
    ElMessage.warning(result.message)
  }
  load()
}

async function cancel() {
  if (!order.value) return
  await ElMessageBox.confirm('确定取消该订单吗？取消后库存将释放。', '取消订单', {
    type: 'warning',
    confirmButtonText: '取消订单',
    cancelButtonText: '再想想'
  })
  await cancelOrder(order.value.id)
  ElMessage.success('订单已取消')
  load()
}

async function confirmReceive() {
  if (!order.value) return
  await ElMessageBox.confirm('确认已收到商品？', '确认收货', {
    confirmButtonText: '确认收货',
    cancelButtonText: '取消'
  })
  await confirmOrder(order.value.id)
  ElMessage.success('已确认收货')
  load()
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

.status-panel {
  padding: 24px 28px;
  margin-bottom: 18px;
}

.status-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 20px;
}

.stamp-lg {
  font-size: 14px;
  padding: 6px 16px;
  border-radius: 6px;
  letter-spacing: 3px;
}

.status-tip {
  margin-top: 10px;
  color: var(--muted);
  font-size: 13px;
}

.head-actions {
  display: flex;
  gap: 10px;
}

.timeline {
  list-style: none;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  padding: 4px 0 2px;
  margin: 0;
}

.timeline li {
  position: relative;
  padding-top: 26px;
  color: var(--muted);
}

.timeline .node {
  position: absolute;
  top: 4px;
  left: 0;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  border: 2px solid var(--line-strong);
  background: var(--surface);
}

.timeline li.done .node {
  border-color: var(--indigo);
  background: var(--indigo);
  box-shadow: inset 0 0 0 2px var(--surface);
}

.timeline .t-title {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: var(--muted);
}

.timeline li.done .t-title {
  color: var(--ink);
}

.timeline .t-time {
  display: block;
  font-size: 11px;
  color: var(--muted);
  margin-top: 3px;
}

.layout {
  display: grid;
  grid-template-columns: 1fr 340px;
  gap: 18px;
  align-items: start;
}

.main {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.block {
  padding: 20px 24px;
}

.block-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 14px;
  margin-bottom: 6px;
  border-bottom: 1px solid var(--line);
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
}

.store-name {
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 15px;
}

.block-title {
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 700;
  padding-bottom: 14px;
  margin-bottom: 14px;
  border-bottom: 1px solid var(--line);
}

.items {
  display: flex;
  flex-direction: column;
}

.item {
  display: grid;
  grid-template-columns: 72px 1fr 90px 54px 100px;
  align-items: center;
  gap: 14px;
  padding: 12px 0;
  border-bottom: 1px dashed var(--line);
}

.item:last-child {
  border-bottom: none;
}

.thumb {
  width: 72px;
  height: 72px;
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
  display: block;
}

.name:hover {
  color: var(--indigo);
}

.small {
  font-size: 12px;
}

.subtotal {
  text-align: right;
  font-size: 15px;
}

.amount-row {
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 16px;
  margin-top: 6px;
  border-top: 1px solid var(--line);
}

.amount {
  font-size: 24px;
}

.ledger {
  display: flex;
  flex-direction: column;
  font-size: 13px;
}

.ledger-row {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  padding: 9px 0;
  border-bottom: 1px dashed var(--line);
}

.ledger-row:last-child {
  border-bottom: none;
}

.ledger-row dt {
  color: var(--muted);
  flex-shrink: 0;
}

.ledger-row dd {
  text-align: right;
  word-break: break-all;
  color: var(--ink);
}

.pay-amount {
  font-size: 16px;
  margin-bottom: 8px;
}

.pay-amount .price {
  font-size: 26px;
}

@media (max-width: 900px) {
  .layout {
    grid-template-columns: 1fr;
  }

  .item {
    grid-template-columns: 56px 1fr 90px;
  }

  .item > .muted:not(.small) {
    display: none;
  }

  .thumb {
    width: 56px;
    height: 56px;
  }

  .timeline {
    grid-template-columns: repeat(2, 1fr);
    row-gap: 18px;
  }
}
</style>
