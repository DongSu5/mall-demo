import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import * as authApi from '@/api/auth'
import { TOKEN_KEY, USER_KEY } from '@/api/http'
import type { LoginResult, UserInfo } from '@/types'

function readStoredUser(): UserInfo | null {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? (JSON.parse(raw) as UserInfo) : null
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(localStorage.getItem(TOKEN_KEY) || '')
  const user = ref<UserInfo | null>(readStoredUser())

  const isLoggedIn = computed(() => !!token.value)
  const role = computed(() => user.value?.role ?? '')
  const isMerchant = computed(() => role.value === 'MERCHANT')
  const isAdmin = computed(() => role.value === 'ADMIN')
  const displayName = computed(() => user.value?.nickname || user.value?.username || '')

  function applyLogin(result: LoginResult) {
    token.value = result.token
    user.value = result.user
    localStorage.setItem(TOKEN_KEY, result.token)
    localStorage.setItem(USER_KEY, JSON.stringify(result.user))
  }

  async function login(payload: { username: string; password: string }) {
    applyLogin(await authApi.login(payload))
  }

  async function register(payload: authApi.RegisterPayload) {
    applyLogin(await authApi.register(payload))
  }

  async function refreshMe() {
    const me = await authApi.fetchMe()
    user.value = me
    localStorage.setItem(USER_KEY, JSON.stringify(me))
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  return {
    token,
    user,
    isLoggedIn,
    role,
    isMerchant,
    isAdmin,
    displayName,
    login,
    register,
    refreshMe,
    logout
  }
})
