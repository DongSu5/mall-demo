<template>
  <div class="audit-page">
    <section class="panel tabs-card">
      <el-tabs v-model="status" @tab-change="reload">
        <el-tab-pane label="全部" name="ALL" />
        <el-tab-pane label="待审核" name="PENDING" />
        <el-tab-pane label="营业中" name="ACTIVE" />
        <el-tab-pane label="已驳回" name="REJECTED" />
        <el-tab-pane label="已封禁" name="BANNED" />
      </el-tabs>
      <span class="muted hint">共 {{ total }} 家店铺</span>
    </section>

    <section class="panel table-card">
      <el-table v-loading="loading" :data="stores" empty-text="没有符合条件的店铺">
        <el-table-column label="店铺" min-width="220">
          <template #default="{ row }">
            <div class="store-cell">
              <div class="logo">
                <img v-if="row.logo" :src="row.logo" alt="" />
                <span v-else>{{ row.name.slice(0, 1) }}</span>
              </div>
              <div>
                <div class="name">{{ row.name }}</div>
                <div class="muted small">{{ row.description || '暂无简介' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="username" label="申请人" width="120" />
        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="STORE_STATUS_TAG[row.status]">{{ STORE_STATUS_TEXT[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="rejectReason" label="驳回原因" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="muted small">{{ row.rejectReason || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="申请时间" width="165">
          <template #default="{ row }">
            <span class="muted small">{{ formatDateTime(row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING'">
              <el-button link type="primary" @click="approve(row)">通过</el-button>
              <el-button link type="danger" @click="reject(row)">驳回</el-button>
            </template>
            <span v-else class="muted small">已处理</span>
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
import { adminStores, approveStore, rejectStore } from '@/api/store'
import { formatDateTime, STORE_STATUS_TAG, STORE_STATUS_TEXT } from '@/utils/format'
import type { StoreInfo } from '@/types'

const stores = ref<StoreInfo[]>([])
const loading = ref(false)
const total = ref(0)
const current = ref(1)
const pageSize = 10
const status = ref('ALL')

async function load() {
  loading.value = true
  try {
    const result = await adminStores({
      status: status.value === 'ALL' ? undefined : status.value,
      current: current.value,
      size: pageSize
    })
    stores.value = result.records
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

async function approve(store: StoreInfo) {
  await ElMessageBox.confirm(
    `通过「${store.name}」的入驻申请？通过后申请人 ${store.username} 将升级为商家。`,
    '审核通过',
    { type: 'warning', confirmButtonText: '通过', cancelButtonText: '取消' }
  )
  await approveStore(store.id)
  ElMessage.success('已通过审核')
  load()
}

async function reject(store: StoreInfo) {
  const { value } = await ElMessageBox.prompt('请填写驳回原因，商家可修改后重新提交', `驳回「${store.name}」`, {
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
.audit-page {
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

.store-cell {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 6px 0;
}

.logo {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  overflow: hidden;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, var(--brand), #ff9a62);
  color: #fff;
  font-weight: 700;
}

.logo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.name {
  font-weight: 600;
  font-size: 14px;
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
