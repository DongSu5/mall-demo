<template>
  <div class="assistant-widget">
    <transition name="panel">
      <div v-if="open" class="panel">
        <header class="panel-head">
          <span class="panel-title">购物助手</span>
          <button class="head-close" :aria-label="'关闭'" @click="open = false">
            <el-icon><Close /></el-icon>
          </button>
        </header>

        <div ref="listEl" class="messages">
          <div v-if="messages.length === 0" class="welcome">
            <p class="welcome-title">你好，我是购物助手</p>
            <p class="welcome-sub">可以帮你找商品、查订单</p>
            <div class="chips">
              <button v-for="q in quickQuestions" :key="q" class="chip" @click="send(q)">
                {{ q }}
              </button>
            </div>
          </div>

          <div v-for="(m, i) in messages" :key="i" class="msg" :class="m.role">
            <div
              class="bubble"
              :class="{ typing: m.thinking }"
              v-html="m.thinking ? '正在思考…' : renderMarkdown(m.content)"
            ></div>
          </div>
        </div>

        <footer class="input-bar">
          <el-input
            v-model="input"
            placeholder="问问商品或订单…"
            size="large"
            :disabled="loading"
            @keyup.enter="send()"
          />
          <el-button
            class="send-btn"
            :icon="Promotion"
            :disabled="loading || !input.trim()"
            @click="send()"
          />
        </footer>
      </div>
    </transition>

    <button class="fab" :class="{ active: open }" :aria-label="'购物助手'" @click="toggle">
      <el-icon :size="22"><ChatDotRound /></el-icon>
    </button>
  </div>
</template>

<script setup lang="ts">
import { nextTick, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { ChatDotRound, Close, Promotion } from '@element-plus/icons-vue'
import { chat } from '@/api/agent'
import { renderMarkdown } from '@/utils/markdown'

interface Msg {
  role: 'user' | 'assistant'
  content: string
  thinking?: boolean
}

const open = ref(false)
const messages = ref<Msg[]>([])
const input = ref('')
const sessionId = ref<string | null>(null)
const loading = ref(false)
const listEl = ref<HTMLElement | null>(null)

const quickQuestions = ['帮我找保温杯', '我的订单有哪些', '看看有哪些分类']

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

async function send(text?: string) {
  const content = (text ?? input.value).trim()
  if (!content || loading.value) return
  messages.value.push({ role: 'user', content })
  input.value = ''
  loading.value = true
  // 先放一条「正在思考」的助手消息，收到回复后在同一气泡里逐字打印
  messages.value.push({ role: 'assistant', content: '', thinking: true })
  const idx = messages.value.length - 1
  scrollToBottom()

  let reply: string
  try {
    const res = await chat(sessionId.value, content)
    sessionId.value = res.session_id
    reply = res.reply
  } catch {
    ElMessage.error('助手暂时不可用，请稍后重试')
    reply = '抱歉，我暂时无法回答，请稍后再试。'
  }
  loading.value = false
  await typeReply(idx, reply)
  scrollToBottom()
}

function sleep(ms: number) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

async function typeReply(idx: number, reply: string) {
  messages.value[idx].thinking = false
  for (let i = 0; i <= reply.length; i++) {
    messages.value[idx].content = reply.slice(0, i)
    scrollToBottom()
    await sleep(12)
  }
}
</script>

<style scoped>
.assistant-widget {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 1000;
}

.fab {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  border: none;
  border-radius: 999px;
  background: var(--indigo);
  color: #fff;
  cursor: pointer;
  box-shadow: 0 6px 20px rgba(28, 36, 48, 0.25);
  transition: background 0.2s, transform 0.2s;
}

.fab:hover {
  background: var(--indigo-deep);
  transform: translateY(-2px);
}

.fab.active {
  background: var(--cinnabar);
}

.panel {
  position: absolute;
  right: 0;
  bottom: 64px;
  display: flex;
  flex-direction: column;
  width: 360px;
  height: 480px;
  max-height: calc(100vh - 120px);
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius);
  box-shadow: 0 12px 40px rgba(28, 36, 48, 0.18);
  overflow: hidden;
}

.panel-head {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: var(--indigo);
  color: #fff;
}

.panel-title {
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 15px;
  letter-spacing: 1px;
}

.head-close {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: #fff;
  cursor: pointer;
}

.head-close:hover {
  background: rgba(255, 255, 255, 0.16);
}

.messages {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 14px;
  overflow-y: auto;
  overflow-x: hidden;
  background: var(--paper);
}

.welcome {
  margin: auto 0;
  text-align: center;
  padding: 0 8px;
}

.welcome-title {
  font-family: var(--font-display);
  font-weight: 700;
  color: var(--ink);
  font-size: 16px;
}

.welcome-sub {
  margin-top: 4px;
  color: var(--muted);
  font-size: 13px;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
  margin-top: 16px;
}

.chip {
  border: 1px solid var(--line-strong);
  border-radius: 999px;
  background: var(--surface);
  color: var(--indigo);
  font-size: 13px;
  padding: 6px 12px;
  cursor: pointer;
}

.chip:hover {
  border-color: var(--indigo);
  background: var(--indigo-soft);
}

.msg {
  display: flex;
  flex-shrink: 0;
  min-width: 0;
  max-width: 100%;
}

.msg.user {
  justify-content: flex-end;
}

.msg.assistant {
  justify-content: flex-start;
}

.bubble {
  min-width: 0;
  max-width: 82%;
  padding: 9px 12px;
  border-radius: 10px;
  font-size: 14px;
  line-height: 1.55;
  word-break: break-word;
  overflow-wrap: anywhere;
}

.msg.user .bubble {
  background: var(--indigo);
  color: #fff;
  border-bottom-right-radius: 4px;
}

.msg.assistant .bubble {
  background: var(--surface);
  color: var(--ink);
  border: 1px solid var(--line);
  border-bottom-left-radius: 4px;
}

.bubble.typing {
  color: var(--muted);
}

.bubble :deep(p) {
  margin: 0;
}

.bubble :deep(ul),
.bubble :deep(ol) {
  margin: 4px 0;
  padding-left: 18px;
}

.bubble :deep(.table-wrap) {
  overflow-x: auto;
  max-width: 100%;
}

.bubble :deep(table) {
  border-collapse: collapse;
  margin: 6px 0;
  font-size: 12px;
}

.bubble :deep(th),
.bubble :deep(td) {
  border: 1px solid var(--line-strong);
  padding: 4px 8px;
  text-align: left;
  white-space: nowrap;
}

.bubble :deep(th) {
  background: var(--indigo-soft);
}

.bubble :deep(code) {
  font-family: var(--font-mono);
  font-size: 0.9em;
  background: var(--paper);
  padding: 0 3px;
  border-radius: 4px;
}

.input-bar {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px;
  border-top: 1px solid var(--line);
  background: var(--surface);
}

.send-btn {
  background: var(--indigo);
  border-color: var(--indigo);
  color: #fff;
}

.send-btn:hover {
  background: var(--indigo-deep);
  border-color: var(--indigo-deep);
  color: #fff;
}

.panel-enter-active,
.panel-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.panel-enter-from,
.panel-leave-to {
  opacity: 0;
  transform: translateY(8px) scale(0.98);
}
</style>
