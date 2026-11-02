import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const routes: RouteRecordRaw[] = [
  { path: '/', redirect: '/shop' },
  { path: '/login', name: 'login', component: () => import('@/views/auth/LoginView.vue'), meta: { guestOnly: true } },
  { path: '/register', name: 'register', component: () => import('@/views/auth/RegisterView.vue'), meta: { guestOnly: true } },
  {
    path: '/shop',
    component: () => import('@/layouts/ShopLayout.vue'),
    children: [
      { path: '', name: 'shop-home', component: () => import('@/views/shop/HomeView.vue') },
      { path: 'product/:id', name: 'product-detail', component: () => import('@/views/shop/ProductDetailView.vue') },
      { path: 'cart', name: 'cart', component: () => import('@/views/shop/CartView.vue'), meta: { requiresAuth: true } },
      { path: 'checkout', name: 'checkout', component: () => import('@/views/shop/CheckoutView.vue'), meta: { requiresAuth: true } },
      { path: 'orders', name: 'orders', component: () => import('@/views/shop/OrdersView.vue'), meta: { requiresAuth: true } },
      { path: 'orders/:id', name: 'order-detail', component: () => import('@/views/shop/OrderDetailView.vue'), meta: { requiresAuth: true } },
      { path: 'seller', name: 'seller-apply', component: () => import('@/views/shop/SellerApplyView.vue'), meta: { requiresAuth: true } }
    ]
  },
  {
    path: '/merchant',
    component: () => import('@/layouts/MerchantLayout.vue'),
    meta: { requiresAuth: true, role: 'MERCHANT' },
    redirect: '/merchant/dashboard',
    children: [
      { path: 'dashboard', name: 'merchant-dashboard', component: () => import('@/views/merchant/DashboardView.vue') },
      { path: 'store', name: 'merchant-store', component: () => import('@/views/merchant/StoreView.vue') },
      { path: 'products', name: 'merchant-products', component: () => import('@/views/merchant/ProductListView.vue') },
      { path: 'products/new', name: 'merchant-product-new', component: () => import('@/views/merchant/ProductEditView.vue') },
      { path: 'products/:id/edit', name: 'merchant-product-edit', component: () => import('@/views/merchant/ProductEditView.vue') },
      { path: 'orders', name: 'merchant-orders', component: () => import('@/views/merchant/OrderListView.vue') }
    ]
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { requiresAuth: true, role: 'ADMIN' },
    redirect: '/admin/dashboard',
    children: [
      { path: 'dashboard', name: 'admin-dashboard', component: () => import('@/views/admin/DashboardView.vue') },
      { path: 'merchants', name: 'admin-merchants', component: () => import('@/views/admin/MerchantAuditView.vue') },
      { path: 'categories', name: 'admin-categories', component: () => import('@/views/admin/CategoryView.vue') },
      { path: 'users', name: 'admin-users', component: () => import('@/views/admin/UserView.vue') },
      { path: 'orders', name: 'admin-orders', component: () => import('@/views/admin/OrderView.vue') },
      { path: 'products', name: 'admin-products', component: () => import('@/views/admin/ProductView.vue') }
    ]
  },
  { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFoundView.vue') }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const auth = useAuthStore()

  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.role && auth.role !== to.meta.role) {
    ElMessage.error('没有访问权限')
    return auth.isLoggedIn ? '/shop' : '/login'
  }
  if (to.meta.guestOnly && auth.isLoggedIn) {
    return '/shop'
  }
  return true
})

export default router
