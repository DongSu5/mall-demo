<template>
  <div class="shop">
    <header class="shop-header">
      <div class="container header-inner">
        <router-link to="/shop" class="brand">
          <span class="brand-seal">优</span>
          <span class="brand-word">
            优选商城
            <span class="brand-sub">每一家好店</span>
          </span>
        </router-link>

        <div class="search">
          <el-input
            v-model="keyword"
            placeholder="搜索商品、品牌"
            size="large"
            clearable
            @keyup.enter="doSearch"
          >
            <template #append>
              <el-button :icon="Search" @click="doSearch">搜索</el-button>
            </template>
          </el-input>
        </div>

        <div class="actions">
          <router-link
            v-if="auth.isLoggedIn"
            to="/shop/cart"
            class="action"
            :title="cart.count > 0 ? `购物车中有 ${cart.count} 件商品` : '购物车为空'"
          >
            <el-icon><ShoppingCart /></el-icon>
            <span>购物车</span>
            <span v-if="cart.count > 0" class="cart-count">{{ cart.count }}</span>
          </router-link>

          <el-dropdown v-if="auth.isLoggedIn" trigger="click">
            <span class="user-chip">
              <el-avatar :size="28" class="avatar">{{ initial }}</el-avatar>
              <span class="user-name">{{ auth.displayName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/shop/orders')">我的订单</el-dropdown-item>
                <el-dropdown-item v-if="auth.isMerchant || auth.isAdmin" @click="goConsole">
                  {{ auth.isAdmin ? '平台后台' : '商家中心' }}
                </el-dropdown-item>
                <el-dropdown-item v-else @click="router.push('/shop/seller')">我要开店</el-dropdown-item>
                <el-dropdown-item divided @click="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>

          <template v-else>
            <router-link to="/login" class="action">登录</router-link>
            <router-link to="/register" class="action signup">注册</router-link>
          </template>
        </div>
      </div>
    </header>

    <main class="shop-main">
      <router-view />
    </main>

    <ShopAssistant v-if="auth.isLoggedIn" />

    <footer class="shop-foot">
      <div class="container">
        <span>优选商城 · 多商家市集</span>
        <span class="muted">好物，来自每一家好店</span>
      </div>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowDown, Search, ShoppingCart } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'
import ShopAssistant from '@/components/ShopAssistant.vue'

const auth = useAuthStore()
const cart = useCartStore()
const route = useRoute()
const router = useRouter()
const keyword = ref('')

const initial = computed(() => (auth.displayName || '?').slice(0, 1).toUpperCase())

// 登录状态变化时同步角标；页面切换后也重新拉取，保证下单、加购等操作后数字及时更新
watch(
  () => auth.isLoggedIn,
  (loggedIn) => {
    if (loggedIn) {
      cart.refresh()
    } else {
      cart.reset()
    }
  }
)
watch(() => route.fullPath, () => cart.refresh(), { immediate: true })

watch(
  () => route.query.keyword,
  (value) => {
    keyword.value = typeof value === 'string' ? value : ''
  },
  { immediate: true }
)

function doSearch() {
  router.push({ name: 'shop-home', query: keyword.value.trim() ? { keyword: keyword.value.trim() } : {} })
}

function goConsole() {
  router.push(auth.isAdmin ? '/admin' : '/merchant')
}

function logout() {
  auth.logout()
  ElMessage.success('已退出登录')
  router.push('/shop')
}
</script>

<style scoped>
.shop {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.shop-header {
  position: sticky;
  top: 0;
  z-index: 20;
  background: rgba(242, 243, 238, 0.9);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid var(--line);
}

.header-inner {
  display: flex;
  align-items: center;
  gap: 32px;
  height: 68px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  white-space: nowrap;
}

.brand-seal {
  width: 34px;
  height: 34px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--cinnabar);
  color: #fff;
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 20px;
  line-height: 1;
  border-radius: 6px;
  box-shadow: inset 0 0 0 1.5px rgba(255, 255, 255, 0.28);
}

.brand-word {
  display: flex;
  flex-direction: column;
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 19px;
  letter-spacing: 1px;
  color: var(--ink);
  line-height: 1.1;
}

.brand-sub {
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 400;
  color: var(--muted);
  letter-spacing: 3px;
}

.search {
  flex: 1;
  max-width: 520px;
}

.search :deep(.el-input__wrapper) {
  border-radius: 8px 0 0 8px;
  box-shadow: 0 0 0 1px var(--line) inset;
  background: var(--surface);
}

.search :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px var(--line-strong) inset;
}

.search :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--indigo) inset;
}

.search :deep(.el-input-group__append) {
  background: var(--indigo);
  border: 1px solid var(--indigo);
  border-radius: 0 8px 8px 0;
  box-shadow: none;
}

.search :deep(.el-input-group__append .el-button) {
  background: transparent;
  border: none;
  color: #fff;
  padding: 0 18px;
}

.search :deep(.el-input-group__append .el-button:hover) {
  background: var(--indigo-deep);
  color: #fff;
}

.actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 20px;
  font-size: 14px;
  color: var(--ink-2);
}

.action {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
}

.action:hover {
  color: var(--indigo);
}

.action.signup {
  background: var(--indigo);
  color: #fff;
  padding: 7px 16px;
  border-radius: 999px;
}

.action.signup:hover {
  background: var(--indigo-deep);
  color: #fff;
}

.cart-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 999px;
  background: var(--cinnabar);
  color: #fff;
  font-size: 11px;
  font-weight: 600;
  line-height: 1;
}

.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  cursor: pointer;
  color: var(--ink-2);
}

.user-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.avatar {
  background: var(--indigo);
  font-size: 12px;
  color: #fff;
}

.shop-main {
  flex: 1;
}

.shop-foot {
  border-top: 1px solid var(--line);
  padding: 22px 0;
  color: var(--ink);
  font-size: 13px;
}

.shop-foot .container {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

@media (max-width: 760px) {
  .header-inner {
    gap: 14px;
    height: 60px;
  }

  .brand-sub {
    display: none;
  }

  .search {
    max-width: none;
  }

  .action .el-icon + span {
    display: none;
  }
}
</style>
