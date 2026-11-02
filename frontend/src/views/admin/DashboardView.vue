<template>
  <div v-loading="loading" class="dashboard">
    <section class="hero">
      <div>
        <div class="eyebrow">PLATFORM OVERVIEW</div>
        <h1>平台运行概览</h1>
        <p>商家、商品、订单与用户都在这里统一治理。</p>
      </div>
      <el-button type="primary" @click="router.push('/admin/merchants')">处理商家审核</el-button>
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
          <span>待审核商家</span>
          <el-button link type="primary" @click="router.push('/admin/merchants')">全部</el-button>
        </div>
        <el-table :data="pendingStores" size="small" empty-text="没有待审核的商家申请">
          <el-table-column prop="name" label="店铺" min-width="140" />
          <el-table-column prop="username" label="申请人" width="110" />
          <el-table-column label="提交时间" width="160">
            <template #default="{ row }">
              <span class="muted small">{{ formatDateTime(row.createdAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" align="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="approve(row)">通过</el-button>
              <el-button link type="danger" @click="reject(row)">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="panel block">
        <div class="block-head">
          <span>最新订单</span>
          <el-button link type="primary" @click="router.push('/admin/orders')">全部</el-button>
        </div>
        <el-table :data="recentOrders" size="small" empty-text="暂无订单">
          <el-table-column prop="orderNo" label="订单号" min-width="160">
            <template #default="{ row }">
              <span class="mono small">{{ row.orderNo }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="storeName" label="店铺" width="120" show-overflow-tooltip />
          <el-table-column label="金额" width="100" align="right">
            <template #default="{ row }">
              <span class="price">{{ formatMoney(row.totalAmount) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="ORDER_STATUS_TAG[row.status]">{{ ORDER_STATUS_TEXT[row.status] }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Goods, List, Shop, User } from '@element-plus/icons-vue'
import { adminUsers } from '@/api/admin'
import { adminStores, approveStore, rejectStore } from '@/api/store'
import { adminProducts } from '@/api/product'
import { adminOrders } from '@/api/order'
import { formatDateTime, formatMoney, ORDER_STATUS_TAG, ORDER_STATUS_TEXT } from '@/utils/format'
import type { Order, StoreInfo } from '@/types'

const router = useRouter()

const loading = ref(false)
const pendingStores = ref<StoreInfo[]>([])
const recentOrders = ref<Order[]>([])

const stats = ref([
  { label: '注册用户', value: 0, icon: User, color: '#2563eb', bg: '#e8f0ff' },
  { label: '入驻店铺', value: 0, icon: Shop, color: '#16a34a', bg: '#e6f7ec' },
  { label: '平台商品', value: 0, icon: Goods, color: '#d97706', bg: '#fdf3e2' },
  { label: '平台订单', value: 0, icon: List, color: '#9333ea', bg: '#f3e8ff' }
])

async function load() {
  loading.value = true
  try {
    const [users, stores, products, orders, pending, recent] = await Promise.all([
      adminUsers({ current: 1, size: 1 }),
      adminStores({ current: 1, size: 1 }),
      adminProducts({ current: 1, size: 1 }),
      adminOrders({ current: 1, size: 1 }),
      adminStores({ status: 'PENDING', current: 1, size: 5 }),
      adminOrders({ current: 1, size: 5 })
    ])
    stats.value[0].value = users.total
    stats.value[1].value = stores.total
    stats.value[2].value = products.total
    stats.value[3].value = orders.total
    pendingStores.value = pending.records
    recentOrders.value = recent.records
  } finally {
    loading.value = false
  }
}

async function approve(store: StoreInfo) {
  await ElMessageBox.confirm(`通过「${store.name}」的入驻申请？通过后申请人将获得商家权限。`, '审核通过', {
    type: 'warning',
    confirmButtonText: '通过',
    cancelButtonText: '取消'
  })
  await approveStore(store.id)
  ElMessage.success('已通过审核')
  load()
}

async function reject(store: StoreInfo) {
  const { value } = await ElMessageBox.prompt('请填写驳回原因', `驳回「${store.name}」`, {
    confirmButtonText: '驳回',
    cancelButtonText: '取消',
    inputPlaceholder: '例如：店铺资料不完整',
    inputValidator: (input) => (input && input.trim() ? true : '请填写驳回原因')
  })
  await rejectStore(store.id, value.trim())
  ElMessage.success('已驳回')
  load()
}

onMounted(load)
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 26px 30px;
  border-radius: 14px;
  color: #fff;
  background:
    radial-gradient(circle at 88% 15%, rgba(120, 160, 255, 0.4), transparent 45%),
    linear-gradient(120deg, #141a24, #1e2a3d);
}

.eyebrow {
  font-size: 11px;
  letter-spacing: 3px;
  color: var(--brand);
  font-weight: 700;
}

.hero h1 {
  font-size: 26px;
  margin: 8px 0 8px;
}

.hero p {
  color: #c3cad6;
  font-size: 13px;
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
  grid-template-columns: 1fr 1fr;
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

.small {
  font-size: 12px;
}

.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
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
