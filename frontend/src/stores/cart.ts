import { ref } from 'vue'
import { defineStore } from 'pinia'
import { getCartCount } from '@/api/cart'
import { useAuthStore } from '@/stores/auth'

/**
 * 购物车角标状态：保存购物车商品总件数，供导航栏等全局位置展示。
 */
export const useCartStore = defineStore('cart', () => {
  const count = ref(0)
  const auth = useAuthStore()

  async function refresh() {
    if (!auth.isLoggedIn) {
      count.value = 0
      return
    }
    try {
      const data = await getCartCount()
      count.value = data.count
    } catch {
      // 角标刷新失败不打断主流程，错误提示由请求拦截器统一处理
    }
  }

  function setCount(value: number) {
    count.value = Math.max(0, value)
  }

  function reset() {
    count.value = 0
  }

  return { count, refresh, setCount, reset }
})
