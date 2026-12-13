import axios from 'axios'
import { ElMessage } from 'element-plus'
import { TOKEN_KEY, USER_KEY } from './http'

export interface ChatResponse {
  session_id: string
  reply: string
}

const agentHttp = axios.create({
  baseURL: '/agent',
  timeout: 60000
})

agentHttp.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

agentHttp.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      ElMessage.error('请先登录')
      const redirect = encodeURIComponent(window.location.pathname + window.location.search)
      window.location.href = `/login?redirect=${redirect}`
    }
    return Promise.reject(error)
  }
)

export async function chat(sessionId: string | null, message: string): Promise<ChatResponse> {
  const { data } = await agentHttp.post<ChatResponse>('/chat', {
    session_id: sessionId,
    message
  })
  return data
}

export async function chatMerchant(sessionId: string | null, message: string): Promise<ChatResponse> {
  const { data } = await agentHttp.post<ChatResponse>('/chat/merchant', {
    session_id: sessionId,
    message
  })
  return data
}
