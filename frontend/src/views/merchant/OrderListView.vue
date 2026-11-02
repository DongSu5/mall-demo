<template>
  <div class="order-page">
    <section class="panel tabs-card">
      <el-tabs v-model="status" @tab-change="reload">
        <el-tab-pane label="全部" name="ALL" />
        <el-tab-pane label="待发货" name="PENDING_SHIPMENT" />
        <el-tab-pane label="待收货" name="PENDING_RECEIPT" />
        <el-tab-pane label="已完成" name="COMPLETED" />
        <el-tab-pane label="待支付" name="PENDING_PAYMENT" />
        <el-tab-pane label="已取消" name="CANCELLED" />
      </el-tabs>
      <span class="muted total-hint">共 {{ total }} 笔订单</span>
    </section>

    <section class="panel table-card">
      <el-table v-loading="loading" :data="orders" empty-text="暂无订单" row-key="id">
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="expand">
              <div v-for="item in row.items" :key="item.id" class="expand-item">
                <div class="thumb">
                  <ProductImage :src="item.productImage" :name="item.productName" />
                </div>
                <div class="expand-info">
                  <div class="name">{{ item.productName }}</div>
                  <div class="muted small">{{ parseSpecs(item.specs) || '默认规格' }}</div>
                </div>
                <span class="muted small">¥{{ formatMoney(item.price) }} × {{ item.quantity }}</span>
                <span class="price">{{ formatMoney(item.subtotal) }}</span>
              </div>
              <div class="expand-foot">
                <span class="muted small">收货：{{ row.receiverName }} {{ row.receiverPhone }}</span>
                <span class="muted small">{{ row.receiverAddress }}</span>
                <span v-if="row.remark" class="muted small">备注：{{ row.remark }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="orderNo" label="订单号" min-width="180">
          <template #default="{ row }">
            <span class="mono">{{ row.orderNo }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="buyerUsername" label="买家" width="110" />
        <el-table-column label="商品" width="80" align="center">
          <template #default="{ row }">{{ row.itemCount }} 件</template>
        </el-table-column>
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
        <el-table-column label="下单时间" width="165">
          <template #default="{ row }">
            <span class="muted small">{{ formatDateTime(row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'PENDING_SHIPMENT'"
              size="small"
              type="primary"
              @click="ship(row)"
            >
              发货
            </el-button>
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
import { merchantOrders, shipOrder } from '@/api/order'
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

async function load() {
  loading.value = true
  try {
    const result = await merchantOrders({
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

async function ship(order: Order) {
  await ElMessageBox.confirm(`确认订单 ${order.orderNo} 已发货？`, '确认发货', {
    type: 'warning',
    confirmButtonText: '确认发货',
    cancelButtonText: '取消'
  })
  await shipOrder(order.id)
  ElMessage.success('已发货')
  load()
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

.total-hint {
  font-size: 13px;
  padding-bottom: 10px;
}

.table-card {
  padding: 8px 20px 20px;
}

.expand {
  padding: 8px 20px 12px 48px;
  background: #fafbfc;
}

.expand-item {
  display: grid;
  grid-template-columns: 48px 1fr 180px 100px;
  align-items: center;
  gap: 14px;
  padding: 8px 0;
  border-bottom: 1px dashed var(--line);
}

.expand-item:last-of-type {
  border-bottom: none;
}

.thumb {
  width: 48px;
  height: 48px;
  border-radius: 8px;
  overflow: hidden;
  background: #f2f3f5;
}

.expand-info {
  min-width: 0;
}

.name {
  font-size: 13px;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.expand-foot {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  padding-top: 8px;
}

.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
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
