<template>
  <div v-loading="loading" class="dashboard">
    <section class="welcome">
      <div>
        <div class="eyebrow">MERCHANT CONSOLE</div>
        <h1>{{ store?.name || '我的店铺' }}</h1>
        <p v-if="store">店铺状态：{{ STORE_STATUS_TEXT[store.status] }} · 数据实时来自后端接口</p>
        <p v-else>还没有店铺？<router-link to="/shop/seller">去申请开店</router-link></p>
      </div>
      <el-button type="primary" @click="router.push('/merchant/products/new')">
        <el-icon><Plus /></el-icon>
        发布商品
      </el-button>
    </section>

    <section class="stats">
      <div v-for="stat in stats" :key="stat.label" class="stat panel">
        <div class="stat-icon" :style="{ background: stat.bg, color: stat.color }">
          <el-icon><component :is="stat.icon" /></el-icon>
        </div>
        <div>
          <div class="stat-value">{{ stat.value }}</div>
          <div class="stat-label">{{ stat.label }}</div>
        </div>
      </div>
    </section>

    <div class="columns">
      <section class="panel block">
        <div class="block-head">
          <span>最近订单</span>
          <el-button link type="primary" @click="router.push('/merchant/orders')">全部订单</el-button>
        </div>
        <el-table :data="recentOrders" size="small" empty-text="暂无订单">
          <el-table-column prop="orderNo" label="订单号" min-width="170">
            <template #default="{ row }">
              <span class="mono">{{ row.orderNo }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="buyerUsername" label="买家" min-width="100" />
          <el-table-column label="金额" width="110" align="right">
            <template #default="{ row }">
              <span class="price">{{ formatMoney(row.totalAmount) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="ORDER_STATUS_TAG[row.status]">{{ ORDER_STATUS_TEXT[row.status] }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="下单时间" width="160">
            <template #default="{ row }">
              <span class="muted small">{{ formatDateTime(row.createdAt) }}</span>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="panel block quick">
        <div class="block-head"><span>快捷入口</span></div>
        <button class="quick-item" @click="router.push('/merchant/products')">
          <el-icon><Goods /></el-icon>
          <span>商品管理</span>
          <em>{{ productTotal }} 个商品</em>
        </button>
        <button class="quick-item" @click="router.push('/merchant/orders')">
          <el-icon><List /></el-icon>
          <span>订单管理</span>
          <em>{{ pendingShipment }} 笔待发货</em>
        </button>
        <button class="quick-item" @click="router.push('/merchant/store')">
          <el-icon><Shop /></el-icon>
          <span>店铺设置</span>
          <em>维护店铺资料</em>
        </button>
        <button class="quick-item" @click="router.push('/shop')">
          <el-icon><Back /></el-icon>
          <span>返回商城</span>
          <em>以买家身份逛逛</em>
        </button>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Back, Goods, List, Plus, Shop, Tickets, TrendCharts, Wallet } from '@element-plus/icons-vue'
import { myStore } from '@/api/store'
import { merchantProducts } from '@/api/product'
import { merchantOrders } from '@/api/order'
import { formatDateTime, formatMoney, ORDER_STATUS_TAG, ORDER_STATUS_TEXT, STORE_STATUS_TEXT } from '@/utils/format'
import type { Order, StoreInfo } from '@/types'

const router = useRouter()

const store = ref<StoreInfo | null>(null)
const loading = ref(false)
const recentOrders = ref<Order[]>([])
const productTotal = ref(0)
const onSaleTotal = ref(0)
const pendingShipment = ref(0)
const completed = ref(0)

const stats = ref([
  { label: '商品总数', value: 0, icon: Goods, color: '#2563eb', bg: '#e8f0ff' },
  { label: '在售商品', value: 0, icon: TrendCharts, color: '#16a34a', bg: '#e6f7ec' },
  { label: '待发货订单', value: 0, icon: Tickets, color: '#d97706', bg: '#fdf3e2' },
  { label: '已完成订单', value: 0, icon: Wallet, color: '#9333ea', bg: '#f3e8ff' }
])

async function load() {
  loading.value = true
  try {
    store.value = await myStore()
    const [all, onSale, pending, done, recent] = await Promise.all([
      merchantProducts({ current: 1, size: 1 }),
      merchantProducts({ status: 'ON_SALE', current: 1, size: 1 }),
      merchantOrders({ status: 'PENDING_SHIPMENT', current: 1, size: 1 }),
      merchantOrders({ status: 'COMPLETED', current: 1, size: 1 }),
      merchantOrders({ current: 1, size: 5 })
    ])
    productTotal.value = all.total
    onSaleTotal.value = onSale.total
    pendingShipment.value = pending.total
    completed.value = done.total
    recentOrders.value = recent.records
    stats.value[0].value = all.total
    stats.value[1].value = onSale.total
    stats.value[2].value = pending.total
    stats.value[3].value = done.total
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.welcome {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 26px 30px;
  border-radius: 14px;
  color: #fff;
  background:
    radial-gradient(circle at 88% 15%, rgba(255, 140, 90, 0.45), transparent 45%),
    linear-gradient(120deg, #1b2028, #33241c);
}

.eyebrow {
  font-size: 11px;
  letter-spacing: 3px;
  color: var(--brand);
  font-weight: 700;
}

.welcome h1 {
  font-size: 26px;
  margin: 8px 0 8px;
}

.welcome p {
  color: #c3cad6;
  font-size: 13px;
}

.welcome a {
  color: var(--brand);
}

.stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.stat {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 20px 22px;
}

.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}

.stat-value {
  font-size: 26px;
  font-weight: 700;
  line-height: 1.1;
}

.stat-label {
  font-size: 12px;
  color: var(--muted);
  margin-top: 4px;
}

.columns {
  display: grid;
  grid-template-columns: 1fr 320px;
  gap: 18px;
  align-items: start;
}

.block {
  padding: 20px 22px;
}

.block-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: 600;
  font-size: 15px;
  margin-bottom: 14px;
}

.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
}

.small {
  font-size: 12px;
}

.quick {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.quick-item {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 13px 14px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fff;
  cursor: pointer;
  text-align: left;
  font-size: 14px;
  color: var(--ink);
  transition: all 0.15s ease;
}

.quick-item:hover {
  border-color: var(--brand);
  background: var(--brand-soft);
}

.quick-item em {
  margin-left: auto;
  font-style: normal;
  font-size: 12px;
  color: var(--muted);
}

.quick-item .el-icon {
  color: var(--brand);
}

@media (max-width: 1000px) {
  .stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .columns {
    grid-template-columns: 1fr;
  }
}
</style>
