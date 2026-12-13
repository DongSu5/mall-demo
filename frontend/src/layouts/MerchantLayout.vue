<template>
  <ConsoleLayout title="商家中心" :menus="menus" />
  <MerchantAssistant v-if="auth.isLoggedIn" />
</template>

<script setup lang="ts">
import ConsoleLayout, { type ConsoleMenu } from '@/components/console/ConsoleLayout.vue'
import MerchantAssistant from '@/components/MerchantAssistant.vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()

const menus: ConsoleMenu[] = [
  { path: '/merchant/dashboard', label: '经营概览', icon: 'DataLine' },
  { path: '/merchant/store', label: '我的店铺', icon: 'Shop' },
  { path: '/merchant/products', label: '商品管理', icon: 'Goods' },
  { path: '/merchant/orders', label: '订单管理', icon: 'List' }
]
</script>
