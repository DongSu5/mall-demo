# 买家端购物助手可视化 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在买家商城（`/shop`）加一个右下角浮动购物助手，买家登录后可通过对话找商品、查订单。

**Architecture:** 新建 `ShopAssistant.vue` 聊天组件挂在 `ShopLayout.vue`；前端通过新增的 `/agent` Vite 代理调用 Python Agent 服务（`http://localhost:8000/chat`），独立 axios 模块 `api/agent.ts` 负责携带 JWT 并直接返回 `{session_id, reply}`。

**Tech Stack:** Vue 3 + TypeScript + Element Plus + Pinia，复用现有 storefront「账本」主题（`--indigo`/`--cinnabar`/`--surface`/`--paper`）。

**Spec:** 设计已于 2026-12-10 在对话中确认（浮动小部件、仅登录可见）。关键决策见下 Global Constraints。

## Global Constraints

- 仅登录用户显示聊天组件（`auth.isLoggedIn` 为真时渲染）。
- 形态为右下角浮动气泡 + 可展开聊天面板，非独立页面/抽屉。
- Agent 服务路由为 `POST /chat`（响应 `{session_id, reply}`，非 `{code,message,data}` 信封），故用独立 axios，不复用 `src/api/http.ts`。
- 代理：Vite `/agent` → `http://localhost:8000`，rewrite 去掉 `/agent` 前缀。
- 会话：组件内用 `ref` 保存 `session_id`，刷新/跳转后重置为新会话，不做持久化。
- 视觉复用 storefront 主题变量：主色 `--indigo`、强调 `--cinnabar`、底 `--surface`/`--paper`、边框 `--line`、圆角 `--radius`。
- 前端无单元测试框架，验证命令为 `npm run type-check`（vue-tsc）与 `npm run build`（vite build）。

## Review Focus

以下输入/失效模式是规格隐含但最可能出问题的，每个绑定到所属任务：

1. Agent 服务未启动或网络失败 → 组件显示友好错误（如「助手暂时不可用」），不白屏、不抛未捕获异常。→ Task 2。
2. 空输入/纯空白消息 → 不发送请求。→ Task 2。
3. 首轮无 `session_id` 传 `null`，后续复用响应里的 `session_id`，否则每次都是新会话、历史丢失。→ Task 1/2。
4. Agent 响应慢（DeepSeek + 工具调用可能 >15s）→ 需要 60s 超时 + 「正在思考…」loading 态。→ Task 1/2。
5. Agent 返回 401（token 过期）→ 组件给出提示，避免静默失败。→ Task 2。

---

### Task 1: Vite 代理 + Agent API 模块

**Files:**
- Modify: `frontend/vite.config.ts`
- Create: `frontend/src/api/agent.ts`

**Interfaces:**
- Produces: `api/agent.ts` 导出 `chat(sessionId: string | null, message: string): Promise<ChatResponse>`，`interface ChatResponse { session_id: string; reply: string }`。用 `axios.create({ baseURL: '/agent', timeout: 60000 })`，请求拦截器从 `localStorage` 读 `TOKEN_KEY`（复用 `@/api/http` 导出的 `TOKEN_KEY`）加 `Authorization: Bearer`。
- Consumes: `@/api/http` 的 `TOKEN_KEY`。

- [ ] **Step 1: 加代理** 在 `vite.config.ts` 的 `proxy` 里加 `'/agent': { target: 'http://localhost:8000', changeOrigin: true, rewrite: (path) => path.replace(/^\/agent/, '') }`。

- [ ] **Step 2: 写 `api/agent.ts`** 按 Interfaces 实现 `chat()`（`POST /chat`，body `{ session_id, message }`，返回 `data`）。

- [ ] **Step 3: 类型检查** 运行 `cd frontend && npm run type-check`，Expected: 无错误。

### Task 2: 聊天组件 + 挂载

**Files:**
- Create: `frontend/src/components/ShopAssistant.vue`
- Modify: `frontend/src/layouts/ShopLayout.vue`

**Interfaces:**
- Produces: `ShopAssistant.vue` 自包含组件（无 props/emits），内部状态 `open`、`messages: {role:'user'|'assistant', content:string}[]`、`input`、`sessionId: string | null`、`loading`。调用 `chat(sessionId, message)`；成功后把 `reply` 追加为 assistant 消息、更新 `sessionId`；失败用 `ElMessage.error` 提示。底部输入框空内容不发送。提供 2~3 个快捷提问 chip。
- `ShopLayout.vue`：在 `<footer>` 前引入 `<ShopAssistant v-if="auth.isLoggedIn" />`。

- [ ] **Step 1: 写组件** `ShopAssistant.vue`：浮动气泡按钮（右下角 fixed）→ 点击切换 `open`；面板（约 360×480，`--surface` 底、`--line` 边框、`--radius` 圆角）含标题栏、消息列表（用户靠右 `--indigo`、助手靠左 `--indigo-soft`）、loading 文案「正在思考…」、底部输入框（`el-input` + 发送按钮）、快捷提问 chips。

- [ ] **Step 2: 挂载** 在 `ShopLayout.vue` 的 `<script setup>` import 组件，模板加 `<ShopAssistant v-if="auth.isLoggedIn" />`。

- [ ] **Step 3: 类型检查 + 构建** 运行 `cd frontend && npm run type-check && npm run build`，Expected: 均无错误。

### Task 3: 端到端冒烟

**Files:** 无（验证任务）

- [ ] **Step 1: 起服务** 启动 MySQL（已运行）、后端 `mvn spring-boot:run`（8080）、Agent `uvicorn app.main:app --port 8000`、前端 `npm run dev`（5173）。

- [ ] **Step 2: 冒烟** 用 buyer1 登录前端，点右下角助手 → 发「帮我找保温杯」→ 确认返回真实商品回答；再发「我的订单有哪些」→ 确认返回订单列表。Expected: 两条均得到真实数据回答。

- [ ] **Step 3: 关闭服务** 停掉后端、Agent、前端进程。
