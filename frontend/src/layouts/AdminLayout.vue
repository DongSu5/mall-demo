<template>
  <ConsoleLayout title="平台管理" :menus="menus" />
</template>

<script setup lang="ts">
import ConsoleLayout, { type ConsoleMenu } from '@/components/console/ConsoleLayout.vue'

const menus: ConsoleMenu[] = [
  { path: '/admin/dashboard', label: '平台概览', icon: 'DataLine' },
  { path: '/admin/merchants', label: '商家审核', icon: 'Shop' },
  { path: '/admin/categories', label: '分类管理', icon: 'Menu' },
  { path: '/admin/users', label: '用户管理', icon: 'User' },
  { path: '/admin/products', label: '商品管理', icon: 'Goods' },
  { path: '/admin/orders', label: '订单总览', icon: 'List' }
]
</script>
