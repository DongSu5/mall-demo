import { nextTick, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { ChatResponse, HistoryMessage, SessionMeta } from '@/api/agent'

export interface ChatMsg {
  role: 'user' | 'assistant'
  content: string
  thinking?: boolean
}

/** 助手聊天需要对接的一组后端接口，买家/卖家各自传不同实现。 */
export interface AssistantBackend {
  chat: (sessionId: string | null, message: string) => Promise<ChatResponse>
  listSessions: () => Promise<SessionMeta[]>
  getMessages: (sessionId: string) => Promise<HistoryMessage[]>
  deleteSession: (sessionId: string) => Promise<void>
}

/**
 * 购物/商家助手共用的聊天逻辑：本地持久化当前会话、发送、逐字打字，
 * 以及历史会话的列表 / 切换 / 删除。
 */
export function useAssistantChat(storageKey: string, backend: AssistantBackend) {
  const open = ref(false)
  const messages = ref<ChatMsg[]>([])
  const input = ref('')
  const sessionId = ref<string | null>(null)
  const loading = ref(false)
  const listEl = ref<HTMLElement | null>(null)
  const sessions = ref<SessionMeta[]>([])
  const showHistory = ref(false)

  function load() {
    try {
      const raw = localStorage.getItem(storageKey)
      if (!raw) return
      const data = JSON.parse(raw)
      if (typeof data.sessionId === 'string') sessionId.value = data.sessionId
      if (Array.isArray(data.messages)) {
        messages.value = data.messages
          .filter((m: ChatMsg) => m && (m.role === 'user' || m.role === 'assistant'))
          .map((m: ChatMsg) => ({ ...m, thinking: false }))
      }
    } catch {
      /* 忽略损坏的本地缓存 */
    }
  }

  function persist() {
    try {
      localStorage.setItem(
        storageKey,
        JSON.stringify({ sessionId: sessionId.value, messages: messages.value })
      )
    } catch {
      /* 隐私模式等写入失败时静默忽略 */
    }
  }

  async function scrollToBottom() {
    await nextTick()
    if (listEl.value) {
      listEl.value.scrollTop = listEl.value.scrollHeight
    }
  }

  function toggle() {
    open.value = !open.value
    if (open.value) scrollToBottom()
  }

  function newSession() {
    if (loading.value) return
    sessionId.value = null
    messages.value = []
    persist()
  }

  function sleep(ms: number) {
    return new Promise((resolve) => setTimeout(resolve, ms))
  }

  async function typeReply(idx: number, reply: string) {
    messages.value[idx].thinking = false
    // 长回复加快打字速度，避免等待过久
    const step = reply.length > 300 ? 4 : 12
    for (let i = 0; i <= reply.length; i++) {
      messages.value[idx].content = reply.slice(0, i)
      await scrollToBottom()
      await sleep(step)
    }
    messages.value[idx].content = reply
  }

  async function send(text?: string) {
    const content = (text ?? input.value).trim()
    if (!content || loading.value) return
    messages.value.push({ role: 'user', content })
    input.value = ''
    loading.value = true
    messages.value.push({ role: 'assistant', content: '', thinking: true })
    const idx = messages.value.length - 1
    await scrollToBottom()

    let reply: string
    try {
      const res = await backend.chat(sessionId.value, content)
      sessionId.value = res.session_id
      reply = res.reply
    } catch {
      ElMessage.error('助手暂时不可用，请稍后重试')
      reply = '抱歉，我暂时无法回答，请稍后再试。'
    }
    loading.value = false
    await typeReply(idx, reply)
    persist()
  }

  async function openSessions() {
    try {
      sessions.value = await backend.listSessions()
    } catch {
      ElMessage.error('历史会话加载失败')
    }
    showHistory.value = true
  }

  function closeHistory() {
    showHistory.value = false
  }

  async function selectSession(sid: string) {
    if (loading.value) return
    try {
      const msgs = await backend.getMessages(sid)
      messages.value = msgs.map((m) => ({ ...m, thinking: false }))
      sessionId.value = sid
      showHistory.value = false
      persist()
      await scrollToBottom()
    } catch {
      ElMessage.error('会话加载失败')
    }
  }

  async function removeSession(sid: string) {
    if (loading.value) return
    try {
      await backend.deleteSession(sid)
      sessions.value = sessions.value.filter((s) => s.session_id !== sid)
      if (sessionId.value === sid) {
        sessionId.value = null
        messages.value = []
        persist()
      }
    } catch {
      ElMessage.error('删除失败')
    }
  }

  load()

  return {
    open, messages, input, sessionId, loading, listEl,
    sessions, showHistory,
    toggle, newSession, send, scrollToBottom,
    openSessions, closeHistory, selectSession, removeSession
  }
}
