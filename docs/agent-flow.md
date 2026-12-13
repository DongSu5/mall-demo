# Agent 执行流程说明

本文说明买家/卖家两个 AI Agent 是如何工作的：组件架构、一次对话的完整链路、工具调用机制、会话存储与安全边界。

## 1. 总体架构

Agent 是**独立的 Python 服务**（FastAPI），通过 HTTP 调用 Java 后端，不直连业务数据。

```
浏览器(Vue)
   │  买家：/chat       卖家：/chat/merchant
   │  (前端 /agent 代理到 8000)
   ▼
Python Agent 服务 (FastAPI, :8000)
   │  ① 会话读写（MySQL agent_session 表）
   │  ② 调用大模型（DeepSeek，OpenAI 兼容协议）
   │  ③ 执行工具时透传 JWT 调 Java
   ▼
Java 后端 (Spring Boot, :8080)
   │  /api/** （鉴权、店铺归属校验、订单状态机）
   ▼
MySQL (mall 库)
```

- **买家 Agent**（`run_buyer_agent`）：工具集 A —— 搜索/商品/购物车/订单。
- **卖家 Agent**（`run_merchant_agent`）：工具集 B —— 商品上架/订单发货/经营统计。
- 两者共用同一套运行时（会话、鉴权、模型路由、工具分发），仅 system prompt 与工具集不同。

## 2. 一次对话的完整流程

以卖家问「本店有哪些待发货订单」为例：

```
1. 前端 MerchantAssistant.vue 输入 → useAssistantChat.send()
2. 调 chatMerchant() → POST /agent/chat/merchant，body {session_id, message}，带 JWT
3. Vite 代理 /agent → localhost:8000，转发到 FastAPI
4. main.py 的 /chat/merchant：
   a. require_token：校验 Authorization: Bearer <JWT>，取出 token
   b. run_chat：
      - extract_user_id(token)：从 JWT 的 sub 解出 userId
      - sid = session_id 或 store.create(userId)：无则新建会话
      - 把用户消息 append 进会话；取出完整历史
      - set_token(token)：写入 contextvar（供工具层透传）
      - run_merchant_agent(history)：
          _run_agent 把 [system + 历史] 发给 DeepSeek
          模型决定调用 list_orders 工具
            → dispatch_tool → merchant._list_orders
            → BackendClient.get("/api/merchant/orders")，附 JWT
            → Java 校验店铺归属，返回本店订单 JSON
            → 结果回填给模型
          模型据此生成回复文本
      - 回复 append 进会话；返回 {session_id, reply}
5. 前端渲染回复（markdown + 逐字打字），本地 localStorage 缓存
```

关键点：**一次请求里模型可能多轮调用工具**（比如先查分类、再搜商品、再查详情），`_run_agent` 里的 `while` 循环负责反复「调模型 → 执行工具 → 回填」，直到模型给出最终文本。

## 3. Agent 主循环（工具调用）

`agent.py` 的 `_run_agent` 是核心：

```
full = [system_prompt, ...历史消息]
loop:
  调用模型(messages=full, tools=工具描述)
  若模型返回 tool_calls:
    逐个执行工具 dispatch_tool(...)
    把结果以 role="tool" 追加进 full
    继续 loop
  否则:
    返回模型的文本回复（结束）
```

- **工具描述（TOOL_SCHEMAS）**：告诉模型「有哪些工具、各要什么参数」，模型据此决定调用哪个工具、传什么参数。
- **工具执行（TOOL_HANDLERS / dispatch_tool）**：按名字分发到真实函数，注入后端 HTTP 客户端执行。
- **容错**：工具抛异常时，把 `{"error": ...}` 回给模型，让模型自行解释或重试，不会让整个请求崩溃。

## 4. 会话存储

按 **userId** 隔离，两层存储：

| 层 | 位置 | 说明 |
|---|---|---|
| 后端 | MySQL `mall.agent_session` 表 | 一条消息一行，按 `(user_id, session_id, id)` 排序还原顺序；服务重启不丢 |
| 前端 | 浏览器 localStorage | key 含 userId（如 `mall-assistant-shop:1`），刷新页面不丢 |

- `session_id` 是后端生成的 uuid，前端首次为 null 时后端新建并回传，之后前端每次携带以续接多轮。
- 「新会话」按钮：前端清空 `session_id` 与消息，下次发送即新建会话。
- 表结构见 `docs/database/migration_agent_session.sql`，由 `DatabaseSessionStore` 启动时自动 `CREATE TABLE IF NOT EXISTS`。

## 5. 工具集

**买家工具（tools/catalog.py、orders.py、cart.py）**

| 工具 | 作用 | Java 接口 |
|---|---|---|
| search_products | 关键词/分类/价格/排序搜索 | /api/products |
| get_product_detail | 商品详情 + SKU + 库存 | /api/products/{id} |
| list_categories | 分类树 | /api/categories |
| get_cart | 购物车（按店铺分组） | /api/cart |
| list_orders / get_order_detail | 本人订单 / 详情 | /api/orders |

**卖家工具（tools/merchant.py）**

| 工具 | 作用 | Java 接口 |
|---|---|---|
| list_my_products / get_product_detail | 本店商品 | /api/merchant/products |
| list_orders / get_order_detail | 本店订单 | /api/merchant/orders |
| get_store_stats | 经营概览计数 | 聚合商品/订单接口 |
| sales_query | 按商品/按天聚合统计 | 聚合订单接口 |
| create_product_draft | 由描述生成商品草稿（不落库） | 调 DeepSeek |
| publish_product / edit_product | 上架 / 编辑 | POST/PUT /api/merchant/products |
| delete_product | 删除 | DELETE /api/merchant/products/{id} |
| set_product_status | 上架/下架 | PUT /api/merchant/products/{id}/status |
| ship_order | 发货 | POST /api/merchant/orders/{id}/ship |

> 统计（get_store_stats / sales_query）是 Python 侧聚合现有列表接口实现的，后端没有独立统计接口。

## 6. 安全与确认机制

- **JWT 透传**：agent 不直连业务表。工具执行时从 contextvar 取出当前用户 token，附到 `Authorization` 头转发给 Java；Java 的登录鉴权、店铺归属校验、订单状态机原样生效，越权会被后端拒绝。
- **会话按 userId 隔离**：后端从 JWT 的 `sub` 解出 userId，会话读写都带 userId，A 用户拿不到 B 用户的会话。
- **写操作 human-in-the-loop**：写工具（上架/发货/删除等）本身只「执行」，不「确认」；由 system prompt 约束模型在调用前先展示草稿/清单并征得用户同意，用户明确确认后才调用写工具。

## 7. 关键文件速查

| 文件 | 职责 |
|---|---|
| `agent-service/app/main.py` | FastAPI 路由 `/chat`、`/chat/merchant`，请求入口 |
| `agent-service/app/agent.py` | 两个 Agent 的 system prompt + `_run_agent` 工具循环 |
| `agent-service/app/tools/__init__.py` | 工具注册中心：buyer/merchant 两套 schema + handler + 分发 |
| `agent-service/app/tools/*.py` | 具体工具实现（调 Java 接口） |
| `agent-service/app/backend.py` | BackendClient：HTTP 调 Java + JWT 透传 |
| `agent-service/app/auth.py` | token 的 contextvar 存取 + 从 JWT 解 userId |
| `agent-service/app/sessions.py` | 会话存储（Memory + MySQL 两实现） |
| `agent-service/app/llm.py` | 商品草稿生成（独立 DeepSeek 调用） |
| `agent-service/app/config.py` | 环境配置（DeepSeek + DB 连接） |
| `frontend/src/components/ShopAssistant.vue` | 买家聊天面板 |
| `frontend/src/components/MerchantAssistant.vue` | 卖家聊天面板 |
| `frontend/src/composables/useAssistantChat.ts` | 前端共用聊天逻辑（本地缓存、新会话、发送） |
| `frontend/src/api/agent.ts` | 前端调 agent 的 axios 封装 |

## 8. 启动方式

```bash
# 1. 后端（Java，需先初始化 MySQL）
cd backend && mvn spring-boot:run          # :8080

# 2. agent 服务（Python）
cd agent-service && python -m uvicorn app.main:app --port 8000   # :8000

# 3. 前端
cd frontend && npm run dev                 # :5173（/agent 代理到 8000）
```
