<template>
  <div class="user-page">
    <section class="panel toolbar">
      <div class="filters">
        <el-input
          v-model="keyword"
          placeholder="搜索用户名 / 昵称"
          clearable
          class="search"
          @keyup.enter="reload"
          @clear="reload"
        />
        <el-select v-model="role" placeholder="全部角色" clearable class="role-select" @change="reload">
          <el-option label="买家" value="BUYER" />
          <el-option label="商家" value="MERCHANT" />
          <el-option label="平台管理员" value="ADMIN" />
        </el-select>
        <el-button type="primary" @click="reload">查询</el-button>
      </div>
      <span class="muted hint">共 {{ total }} 位用户</span>
    </section>

    <section class="panel table-card">
      <el-table v-loading="loading" :data="users" empty-text="没有符合条件的用户">
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="user-cell">
              <el-avatar :size="36" class="avatar">{{ (row.nickname || row.username).slice(0, 1) }}</el-avatar>
              <div>
                <div class="name">{{ row.nickname || row.username }}</div>
                <div class="muted small">@{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="140">
          <template #default="{ row }">
            <span class="muted">{{ row.phone || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="130" align="center">
          <template #default="{ row }">
            <el-tag
              size="small"
              :type="row.role === 'ADMIN' ? 'danger' : row.role === 'MERCHANT' ? 'warning' : 'info'"
              effect="plain"
            >
              {{ ROLE_TEXT[row.role] || row.role }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 0 ? 'danger' : 'success'">
              {{ row.status === 0 ? '已禁用' : '正常' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="170">
          <template #default="{ row }">
            <span class="muted small">{{ formatDateTime(row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" align="center" fixed="right">
          <template #default="{ row }">
            <span v-if="row.id === auth.user?.id" class="muted small">当前账号</span>
            <el-button
              v-else
              link
              :type="row.status === 0 ? 'primary' : 'danger'"
              @click="toggleStatus(row)"
            >
              {{ row.status === 0 ? '启用' : '禁用' }}
            </el-button>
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
import { adminUsers, updateUserStatus } from '@/api/admin'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime, ROLE_TEXT } from '@/utils/format'
import type { UserInfo } from '@/types'

const auth = useAuthStore()

const users = ref<UserInfo[]>([])
const loading = ref(false)
const total = ref(0)
const current = ref(1)
const pageSize = 10
const keyword = ref('')
const role = ref('')

async function load() {
  loading.value = true
  try {
    const result = await adminUsers({
      keyword: keyword.value || undefined,
      role: role.value || undefined,
      current: current.value,
      size: pageSize
    })
    users.value = result.records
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

async function toggleStatus(user: UserInfo) {
  const next = user.status === 0 ? 1 : 0
  const action = next === 1 ? '启用' : '禁用'
  await ElMessageBox.confirm(`确定${action}用户「${user.username}」吗？`, `${action}用户`, {
    type: 'warning',
    confirmButtonText: action,
    cancelButtonText: '取消'
  })
  await updateUserStatus(user.id, next)
  ElMessage.success(`已${action}`)
  load()
}

onMounted(load)
</script>

<style scoped>
.user-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 20px;
  flex-wrap: wrap;
}

.filters {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.search {
  width: 240px;
}

.role-select {
  width: 150px;
}

.hint {
  font-size: 13px;
}

.table-card {
  padding: 8px 20px 20px;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 6px 0;
}

.avatar {
  background: var(--brand);
  flex-shrink: 0;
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
