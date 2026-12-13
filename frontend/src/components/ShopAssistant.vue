<template>
  <div class="assistant-widget">
    <transition name="panel">
      <div v-if="open" class="panel">
        <header class="panel-head">
          <div class="head-title">
            <span class="head-mark">优</span>
            <span class="head-text">购物助手</span>
          </div>
          <div class="head-actions">
            <button class="new-session" title="历史会话" :aria-label="'历史会话'" @click="openSessions">
              <el-icon><Clock /></el-icon>
              <span>历史</span>
            </button>
            <button class="new-session" title="开启新会话" :aria-label="'开启新会话'" @click="newSession">
              <el-icon><Plus /></el-icon>
              <span>新会话</span>
            </button>
            <button class="head-close" :aria-label="'关闭'" @click="open = false">
              <el-icon><Close /></el-icon>
            </button>
          </div>
        </header>

        <div ref="listEl" class="messages">
          <div v-if="showHistory" class="history-panel">
            <div class="history-head">
              <span class="history-head-title">历史会话</span>
              <button class="history-back" @click="closeHistory">返回</button>
            </div>
            <div v-if="sessions.length === 0" class="history-empty">暂无历史会话</div>
            <div v-for="s in sessions" :key="s.session_id" class="history-item">
              <button class="history-main" @click="selectSession(s.session_id)">
                <span class="history-title">{{ s.title || '新会话' }}</span>
                <span class="history-meta">{{ s.message_count }} 条 · {{ formatTime(s.updated_at) }}</span>
              </button>
              <button class="history-delete" :aria-label="'删除会话'" @click="confirmRemove(s)">
                <el-icon><Delete /></el-icon>
              </button>
            </div>
          </div>

          <template v-else>
            <div v-if="messages.length === 0" class="welcome">
              <div class="welcome-avatar"><el-icon><MagicStick /></el-icon></div>
              <p class="welcome-title">你好，我是购物助手</p>
              <p class="welcome-sub">帮你找商品、查订单、跟进展</p>
              <div class="chips">
                <button v-for="q in quickQuestions" :key="q" class="chip" @click="send(q)">
                  {{ q }}
                </button>
              </div>
            </div>

            <div v-for="(m, i) in messages" :key="i" class="msg" :class="m.role">
              <div v-if="m.role === 'assistant'" class="avatar ai">
                <el-icon><MagicStick /></el-icon>
              </div>
              <div class="bubble" :class="{ typing: m.thinking }">
                <span v-if="m.thinking" class="typing-dots"><i></i><i></i><i></i></span>
                <span v-else class="md" v-html="renderMarkdown(m.content)"></span>
              </div>
              <div v-if="m.role === 'user'" class="avatar user">{{ initial }}</div>
            </div>
          </template>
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
      <el-icon :size="26"><ChatDotRound /></el-icon>
    </button>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { ElMessageBox } from 'element-plus'
import { ChatDotRound, Clock, Close, Delete, MagicStick, Plus, Promotion } from '@element-plus/icons-vue'
import { chat, deleteSession, getSessionMessages, listSessions, type SessionMeta } from '@/api/agent'
import { useAuthStore } from '@/stores/auth'
import { useAssistantChat } from '@/composables/useAssistantChat'
import { renderMarkdown } from '@/utils/markdown'

const auth = useAuthStore()
const initial = computed(() => (auth.displayName || '我').slice(0, 1).toUpperCase())

const quickQuestions = ['帮我找保温杯', '我的订单有哪些', '看看有哪些分类']

const { open, messages, input, loading, listEl, sessions, showHistory, toggle, newSession, send, openSessions, closeHistory, selectSession, removeSession } = useAssistantChat(
  `mall-assistant-shop:${auth.user?.id ?? 'anon'}`,
  { chat, listSessions, getMessages: getSessionMessages, deleteSession }
)

function formatTime(ts: string) {
  if (!ts) return ''
  const d = new Date(ts)
  if (Number.isNaN(d.getTime())) return ''
  const now = new Date()
  if (d.toDateString() === now.toDateString()) {
    return d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  }
  return `${d.getMonth() + 1}/${d.getDate()} ${d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })}`
}

async function confirmRemove(s: SessionMeta) {
  try {
    await ElMessageBox.confirm('删除后不可恢复，确认删除该会话？', '删除会话', { type: 'warning' })
  } catch {
    return
  }
  await removeSession(s.session_id)
}
</script>

<style scoped>
.assistant-widget {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 1000;
}

/* ---- 悬浮入口（显眼） ---- */
.fab {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 58px;
  height: 58px;
  border: none;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--indigo), var(--indigo-deep));
  color: #fff;
  cursor: pointer;
  box-shadow: 0 10px 28px rgba(43, 70, 110, 0.45), 0 2px 8px rgba(43, 70, 110, 0.3);
  transition: transform 0.2s, box-shadow 0.2s;
}

.fab::before {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: 50%;
  border: 2px solid var(--indigo);
  animation: fab-pulse 2.4s ease-out infinite;
}

.fab:hover {
  transform: translateY(-3px);
  box-shadow: 0 14px 34px rgba(43, 70, 110, 0.55), 0 4px 12px rgba(43, 70, 110, 0.35);
}

.fab.active::before {
  animation: none;
  opacity: 0;
}

@keyframes fab-pulse {
  0% { transform: scale(1); opacity: 0.65; }
  100% { transform: scale(1.65); opacity: 0; }
}

/* ---- 面板 ---- */
.panel {
  position: absolute;
  right: 0;
  bottom: 72px;
  display: flex;
  flex-direction: column;
  width: 380px;
  height: 520px;
  max-height: calc(100vh - 120px);
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  box-shadow: 0 18px 48px rgba(28, 36, 48, 0.22);
  overflow: hidden;
}

.panel-head {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 12px 14px;
  background: linear-gradient(135deg, var(--indigo), var(--indigo-deep));
  color: #fff;
}

.head-title {
  display: flex;
  align-items: center;
  gap: 9px;
}

.head-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  background: var(--cinnabar);
  border-radius: 7px;
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 16px;
  box-shadow: inset 0 0 0 1.5px rgba(255, 255, 255, 0.3);
}

.head-text {
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 16px;
  letter-spacing: 1px;
}

.head-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}

.new-session {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 10px;
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.12);
  color: #fff;
  font-size: 12px;
  cursor: pointer;
  transition: background 0.15s;
}

.new-session:hover {
  background: rgba(255, 255, 255, 0.24);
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
  background: rgba(255, 255, 255, 0.18);
}

/* ---- 消息区 ---- */
.messages {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 16px 14px;
  overflow-y: auto;
  overflow-x: hidden;
  background: var(--paper);
}

.welcome {
  margin: auto 0;
  text-align: center;
  padding: 0 8px;
}

.welcome-avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  margin: 0 auto 14px;
  border-radius: 16px;
  background: linear-gradient(135deg, var(--indigo), var(--indigo-deep));
  color: #fff;
  font-size: 24px;
  box-shadow: 0 8px 20px rgba(43, 70, 110, 0.3);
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
  transition: border-color 0.15s, background 0.15s;
}

.chip:hover {
  border-color: var(--indigo);
  background: var(--indigo-soft);
}

.msg {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  max-width: 100%;
}

.msg.user {
  justify-content: flex-end;
}

.msg.assistant {
  justify-content: flex-start;
}

.avatar {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  font-size: 14px;
  font-weight: 600;
}

.avatar.ai {
  background: linear-gradient(135deg, var(--indigo), var(--indigo-deep));
  color: #fff;
}

.avatar.user {
  background: var(--cinnabar);
  color: #fff;
  font-family: var(--font-display);
}

.bubble {
  min-width: 0;
  max-width: 76%;
  padding: 10px 13px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.6;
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
  box-shadow: 0 1px 3px rgba(28, 36, 48, 0.05);
}

.bubble.typing {
  color: var(--muted);
  padding: 14px 13px;
}

.typing-dots {
  display: inline-flex;
  gap: 4px;
}

.typing-dots i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--muted);
  animation: dot-blink 1.2s infinite;
}

.typing-dots i:nth-child(2) { animation-delay: 0.2s; }
.typing-dots i:nth-child(3) { animation-delay: 0.4s; }

@keyframes dot-blink {
  0%, 80%, 100% { opacity: 0.25; }
  40% { opacity: 1; }
}

/* markdown 内容 */
.md :deep(p) { margin: 0; }
.md :deep(ul), .md :deep(ol) { margin: 4px 0; padding-left: 18px; }
.md :deep(.table-wrap) { overflow-x: auto; max-width: 100%; }
.md :deep(table) { border-collapse: collapse; margin: 6px 0; font-size: 12px; }
.md :deep(th), .md :deep(td) { border: 1px solid var(--line-strong); padding: 4px 8px; text-align: left; white-space: nowrap; }
.md :deep(th) { background: var(--indigo-soft); }
.md :deep(code) { font-family: var(--font-mono); font-size: 0.9em; background: var(--paper); padding: 0 3px; border-radius: 4px; }

/* ---- 输入栏 ---- */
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

@media (prefers-reduced-motion: reduce) {
  .fab::before { animation: none; }
  .typing-dots i { animation: none; opacity: 0.5; }
}

/* ---- 历史会话面板 ---- */
.history-panel {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.history-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}

.history-head-title {
  font-family: var(--font-display);
  font-weight: 700;
  color: var(--ink);
  font-size: 15px;
}

.history-back {
  border: none;
  background: transparent;
  color: var(--indigo);
  font-size: 13px;
  cursor: pointer;
}

.history-empty {
  margin: auto 0;
  text-align: center;
  color: var(--muted);
  font-size: 13px;
  padding: 40px 0;
}

.history-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.history-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 10px 12px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--surface);
  cursor: pointer;
  text-align: left;
  transition: border-color 0.15s, background 0.15s;
}

.history-main:hover {
  border-color: var(--indigo);
  background: var(--indigo-soft);
}

.history-title {
  color: var(--ink);
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.history-meta {
  color: var(--muted);
  font-size: 12px;
}

.history-delete {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: var(--muted);
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}

.history-delete:hover {
  background: rgba(224, 74, 74, 0.1);
  color: #e04a4a;
}
</style>
