<template>
  <div class="console">
    <aside class="console-side">
      <div class="console-brand">
        <span class="dot"></span>
        {{ title }}
      </div>
      <el-menu
        :default-active="route.path"
        router
        class="console-menu"
        background-color="transparent"
        text-color="#c3cad6"
        active-text-color="#ffffff"
      >
        <el-menu-item v-for="menu in menus" :key="menu.path" :index="menu.path">
          <el-icon><component :is="menu.icon" /></el-icon>
          <span>{{ menu.label }}</span>
        </el-menu-item>
      </el-menu>
      <router-link to="/shop" class="back-shop">
        <el-icon><Back /></el-icon>
        返回商城
      </router-link>
    </aside>

    <div class="console-body">
      <header class="console-header">
        <div class="console-title">{{ currentTitle }}</div>
        <div class="console-user">
          <el-avatar :size="30" class="avatar">{{ initial }}</el-avatar>
          <span>{{ auth.displayName }}</span>
          <el-divider direction="vertical" />
          <el-button link @click="logout">退出登录</el-button>
        </div>
      </header>
      <main class="console-main">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

export interface ConsoleMenu {
  path: string
  label: string
  icon: string
}

const props = defineProps<{
  title: string
  menus: ConsoleMenu[]
}>()

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const currentTitle = computed(
  () => props.menus.find((menu) => route.path === menu.path)?.label ?? props.title
)
const initial = computed(() => (auth.displayName || '?').slice(0, 1).toUpperCase())

function logout() {
  auth.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.console {
  display: flex;
  min-height: 100vh;
}

.console-side {
  display: flex;
  flex-direction: column;
  width: 228px;
  flex-shrink: 0;
  background: #111827;
  padding: 20px 12px;
}

.console-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #fff;
  font-size: 17px;
  font-weight: 700;
  padding: 4px 10px 20px;
}

.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--brand);
}

.console-menu {
  border-right: none;
  flex: 1;
}

.console-menu :deep(.el-menu-item) {
  border-radius: 8px;
  margin-bottom: 4px;
}

.console-menu :deep(.el-menu-item.is-active) {
  background: rgba(255, 107, 53, 0.18);
}

.back-shop {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #9aa3b2;
  font-size: 13px;
  padding: 12px 12px 4px;
}

.back-shop:hover {
  color: #fff;
}

.console-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.console-header {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  background: #fff;
  border-bottom: 1px solid var(--line);
}

.console-title {
  font-size: 16px;
  font-weight: 600;
}

.console-user {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  color: var(--ink-2);
}

.avatar {
  background: var(--brand);
  font-size: 13px;
}

.console-main {
  padding: 24px 28px 40px;
}
</style>
