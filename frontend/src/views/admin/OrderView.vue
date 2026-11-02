<template>
  <div class="order-page">
    <section class="panel tabs-card">
      <el-tabs v-model="status" @tab-change="reload">
        <el-tab-pane label="全部" name="ALL" />
        <el-tab-pane label="待支付" name="PENDING_PAYMENT" />
        <el-tab-pane label="待发货" name="PENDING_SHIPMENT" />
        <el-tab-pane label="待收货" name="PENDING_RECEIPT" />
        <el-tab-pane label="已完成" name="COMPLETED" />
        <el-tab-pane label="已取消" name="CANCELLED" />
      </el-tabs>
      <span class="muted hint">共 {{ total }} 笔订单</span>
    </section>

    <section class="panel table-card">
      <el-table v-loading="loading" :data="orders" empty-text="暂无订单">
        <el-table-column label="订单号" min-width="185">
          <template #default="{ row }">
            <span class="mono">{{ row.orderNo }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="storeName" label="店铺" width="150" show-overflow-tooltip />
        <el-table-column prop="buyerUsername" label="买家" width="110" />
        <el-table-column label="金额" width="120" align="right">
          <template #default="{ row }">
            <span class="price">{{ formatMoney(row.totalAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="ORDER_STATUS_TAG[row.status]">{{ ORDER_STATUS_TEXT[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="收货人" width="110">
          <template #default="{ row }">{{ row.receiverName }}</template>
        </el-table-column>
        <el-table-column label="下单时间" width="165">
          <template #default="{ row }">
            <span class="muted small">{{ formatDateTime(row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="showDetail(row)">详情</el-button>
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

    <el-dialog v-model="dialog" title="订单详情" width="640px">
      <template v-if="detail">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="订单号" :span="2">
            <span class="mono">{{ detail.orderNo }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="店铺">{{ detail.storeName }}</el-descriptions-item>
          <el-descriptions-item label="买家">{{ detail.buyerUsername }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag size="small" :type="ORDER_STATUS_TAG[detail.status]">
              {{ ORDER_STATUS_TEXT[detail.status] }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="金额">
            <span class="price">{{ formatMoney(detail.totalAmount) }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="收货人">{{ detail.receiverName }} {{ detail.receiverPhone }}</el-descriptions-item>
          <el-descriptions-item label="地址">{{ detail.receiverAddress }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="2">{{ detail.remark || '无' }}</el-descriptions-item>
        </el-descriptions>

        <div class="items-title">商品明细</div>
        <div v-for="item in detail.items" :key="item.id" class="item-row">
          <span class="item-name">{{ item.productName }}</span>
          <span class="muted small">{{ parseSpecs(item.specs) || '默认规格' }}</span>
          <span class="muted small">¥{{ formatMoney(item.price) }} × {{ item.quantity }}</span>
          <span class="price">{{ formatMoney(item.subtotal) }}</span>
        </div>

        <div class="time-line">
          <span>下单 {{ formatDateTime(detail.createdAt) }}</span>
          <span>支付 {{ formatDateTime(detail.payTime) }}</span>
          <span>发货 {{ formatDateTime(detail.shipTime) }}</span>
          <span>收货 {{ formatDateTime(detail.receiveTime) }}</span>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { adminOrders } from '@/api/order'
import {
  formatDateTime,
  formatMoney,
  ORDER_STATUS_TAG,
  ORDER_STATUS_TEXT,
  parseSpecs
} from '@/utils/format'
import type { Order } from '@/types'

const orders = ref<Order[]>([])
const loading = ref(false)
const total = ref(0)
const current = ref(1)
const pageSize = 10
const status = ref('ALL')
const dialog = ref(false)
const detail = ref<Order | null>(null)

async function load() {
  loading.value = true
  try {
    const result = await adminOrders({
      status: status.value === 'ALL' ? undefined : status.value,
      current: current.value,
      size: pageSize
    })
    orders.value = result.records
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

function showDetail(order: Order) {
  detail.value = order
  dialog.value = true
}

onMounted(load)
</script>

<style scoped>
.order-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.tabs-card {
  padding: 10px 22px 4px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.tabs-card :deep(.el-tabs__header) {
  margin-bottom: 0;
}

.hint {
  font-size: 13px;
  padding-bottom: 10px;
}

.table-card {
  padding: 8px 20px 20px;
}

.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
}

.small {
  font-size: 12px;
}

.items-title {
  font-size: 14px;
  font-weight: 600;
  margin: 18px 0 10px;
}

.item-row {
  display: grid;
  grid-template-columns: 1fr 160px 150px 90px;
  gap: 12px;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px dashed var(--line);
  font-size: 13px;
}

.item-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.time-line {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  margin-top: 16px;
  font-size: 12px;
  color: var(--muted);
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
