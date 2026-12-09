# 买家端 / 卖家端 Agent 设计

- 日期：2026-12-08
- 状态：草案（待确认）
- 关联系统：多商家电商平台（mall），Java 21 + Spring Boot 3.3 后端、Vue 3 前端、MySQL 8

## 1. 背景与意图

现有 mall 平台是前后端分离的多商家电商系统，买家/商家/平台三角色，核心链路为「浏览/搜索 → 购物车 → 按商家拆单 → 模拟支付 → 发货 → 确认收货 → 完成」，另有开店申请与审核流程。

本设计目标是在**买家端**与**卖家端**各引入一个 AI Agent，用自然语言对话的方式覆盖各自高频、重复、依赖查询的操作，降低使用门槛并减少人工运营成本。

关键决定：Agent 用 **Python 独立服务**实现，通过 **HTTP 调用现有 Java 后端的 REST 接口**（透传用户 JWT），不直连数据库。这样自动继承现有鉴权、店铺归属校验与订单状态机，Python 侧几乎无需重写安全逻辑。

## 2. 目标 / 非目标 / 反目标

### 目标

- 买家端一个 Agent，覆盖「找商品」与「订单咨询/操作」两类对话需求。
- 卖家端一个 Agent，覆盖「商品上架」「经营分析」「订单处理」三类需求。
- Agent 只读/操作**当前登录用户本人（买家）或当前店铺（卖家）**的数据。
- 所有写操作（下单/取消/发货/上架等）必须经用户明确确认后才执行。

### 非目标（本期不做）

- 平台管理端 Agent（审核/合规/平台运营分析）。
- 语义搜索 / 向量检索（商品向量化）——这是导购 Agent 的增强项，本期先依赖现有关键词搜索。
- 全自动审核、自动改价、自动退款等无人值守写操作。

### 反目标（做了就算失败）

- Agent 绕过现有 Java 鉴权/店铺归属校验直接改数据。
- Agent 自行直连 MySQL 或放开 SQL，破坏业务一致性与安全边界。
- 因引入 Agent 改动现有 Java 后端的核心业务逻辑（状态机、拆单、库存）。

## 3. 约束

- 现有后端为 Java 单体，保持不动；Python 作为**新增独立服务**接入。
- 模型默认使用 Claude：主循环 `claude-opus-5-5`，无状态子任务用 `claude-haiku-5-5`。
- 数据访问统一走 Java 现有 `/api/**` 接口，身份通过 JWT 透传。
- 前端只加对话入口与「确认卡」交互，不重做现有页面。

## 4. 方案选择（Approaches）

| 方案 | 说明 | 取舍 | 结论 |
|---|---|---|---|
| A. Python 服务调用 Java REST（透传 JWT） | Agent 通过 httpx 调用现有 `/api/**`，身份用当前用户 JWT | 复用全部鉴权/业务逻辑；多一跳 HTTP，延迟略增 | **采用** |
| B. Python 服务直连 MySQL | Agent 直接读写库 | 读更简单，但绕过业务逻辑/安全，易与 Java 状态机漂移 | 否决 |
| C. 用 Java 实现 Agent | 在 Spring Boot 内接 Claude SDK | 少一个服务，但与「用 Python 实现」的要求冲突 | 否决 |

选用 A 的原因：现有后端已实现越权防护、店铺归属校验、订单状态机、库存原子扣减等关键不变量，方案 A 让 Agent 无条件复用它们，是成本最低且最安全的一条路径。

## 5. 总体架构

```
浏览器(Vue) ──▶ Python Agent 服务(FastAPI) ──▶ Java 后端(/api/**)
                    │   Anthropic SDK（tool use）
                    └──▶ Claude API

   买家 Agent  ── 工具集A（搜索/商品/购物车/订单）
   卖家 Agent  ── 工具集B（商品上架/订单发货/经营统计）
```

- **一个服务、两个 Agent**：共享会话存储、鉴权透传、模型路由、prompt caching；仅 system prompt 与工具集不同。
- **身份透传**：前端把当前用户 JWT 传给 Python 服务，Python 用 httpx 转发到 Java 的 `Authorization: Bearer`。Java 的 `SecurityUtils.userId()`、商家接口店铺归属校验、订单状态机**原样生效**。
- **接入面**：采用 Claude API + tool use（自托管），而非 Managed Agents——后者是独立托管沙箱，无法触达内网 Java 后端与数据库；本场景是「嵌入自有业务」的自托管场景。

## 6. 买家端 Agent 设计

**定位**：一个对话入口覆盖「帮我找商品」与「我的订单怎么了」。

**system prompt 要点**：

- 你是本商城购物助手，只服务当前登录买家本人，永远只读/操作「本人」数据。
- 涉及取消订单、确认收货、加购、下单等**写操作**，必须先向用户说明并征得确认，不得擅自执行。
- 金额、库存、时间以工具返回为准，不编造。

**工具集**（写操作全部二次确认）：

| 工具 | 作用 | 对应 Java 接口 | 读写 |
|---|---|---|---|
| `search_products` | 关键词/分类/价格/排序搜索 | `/api/products` | 只读 |
| `get_product_detail` | 商品详情 + SKU + 库存 | `/api/products/{id}` | 只读 |
| `list_categories` | 分类树 | `/api/categories` | 只读 |
| `get_cart` | 购物车（按店铺分组） | `/api/cart` | 只读 |
| `list_orders` / `get_order_detail` | 本人订单 / 时间线 | `/api/orders` | 只读 |
| `add_to_cart` | 加购 | `/api/cart` | 写·确认 |
| `cancel_order` | 取消订单（回滚库存） | `/api/orders/{id}/cancel` | 写·确认 |
| `confirm_receipt` | 确认收货 | `/api/orders/{id}/confirm` | 写·确认 |

**示例流程**：用户说「500 以内适合送爸妈的保温杯」→ Agent 调用 `list_categories` + `search_products`（`price_max=500`）→ 汇总 2~3 款并说明理由 → 用户点「看看这个」→ `get_product_detail` → 用户「加购物车」→ `add_to_cart`（先回确认）。

## 7. 卖家端 Agent 设计

**定位**：一个入口覆盖「帮我上架商品」「本店最近卖得怎么样」「有哪些待发货」。

**system prompt 要点**：

- 你服务的是**当前店铺**，只能读/写本店商品与订单（Java 侧强制校验，超出范围会报错）。
- 上架/改价/上下架/发货等写操作先出**草稿或清单**，商家确认后才执行。
- 经营分析只做只读统计，不执行任何变更。

**工具集**：

| 工具 | 作用 | 对应 Java 接口 | 读写 |
|---|---|---|---|
| `list_categories` | 分类树（选分类用） | `/api/categories` | 只读 |
| `list_my_products` / `get_product_detail` | 本店商品 | `/api/merchant/products` | 只读 |
| `create_product_draft` | 由描述生成标题/卖点/分类/价格/SKU 草稿 | 调 Claude 生成，不落库 | 无 |
| `publish_product` | 确认草稿后真正上架 | `/api/merchant/products` | 写·确认 |
| `list_orders` / `get_order_detail` | 本店订单 | `/api/merchant/orders` | 只读 |
| `ship_order` | 发货（推进状态机） | `/api/merchant/orders/{id}/ship` | 写·确认 |
| `get_store_stats` | 经营概览（商品/待发货/已完成/最近订单） | `/api/merchant/overview` | 只读 |
| `sales_query` | 按时间/商品聚合统计（自然语言转只读查询） | 复用统计逻辑 | 只读 |

**关键设计**：`create_product_draft` 与 `publish_product` 分离——生成草稿是无状态单次调用（可降 `haiku-5-5`），真正落库必须经商家确认后的 `publish_product`。

## 8. 共享运行时设计

### 8.1 鉴权透传

请求进入时把 JWT 存入 `contextvars`，工具函数里统一取用，httpx 转发给 Java。Java 侧无需任何改动。

### 8.2 会话与上下文

- 每用户每 Agent 一条会话，存 Redis/DB（序列化 `messages`）。
- **prompt caching**：system prompt + 工具定义稳定放最前并打 `cache_control` 断点，多轮对话只增量计费。
- 长会话用服务端 compaction 或上下文编辑，避免撑爆 1M 上下文。

### 8.3 模型路由

- 主循环固定 `claude-opus-5-5`（**中途不换主循环模型**，否则破坏 prompt cache）。
- 无状态子任务单独调用 `claude-haiku-5-5`：入口意图分类、商品文案草稿生成。

### 8.4 写操作 human-in-the-loop

工具函数不直接执行副作用，而是返回结构化「待确认操作」；前端渲染确认卡片，用户点确认后由专门接口真正执行。模型无法绕过确认直接改数据。

### 8.5 结构化输出

草稿/审核结果用 `client.messages.parse(..., output_format=PydanticModel)` 保证可解析。

## 9. Python 技术栈与代码骨架（示意）

技术栈：Python 3.10+、FastAPI、`anthropic` 官方 SDK、httpx、Redis（会话）、contextvars（身份透传）。

```python
# app/tools/catalog.py
from anthropic import beta_tool
from .backend import backend_get   # httpx 客户端，自动带当前 JWT

@beta_tool
def search_products(keyword: str, category_id: int | None = None,
                    price_min: float | None = None, price_max: float | None = None,
                    sort: str = "latest", page: int = 1, size: int = 10) -> dict:
    """买家想按关键词/分类/价格/排序找商品时调用。sort 取 latest/sales/price_asc/price_desc。"""
    return backend_get("/api/products", params={...})
```

```python
# app/agents/base.py —— 运行一次 Agent 回合
import anthropic
client = anthropic.Anthropic()   # 读 ANTHROPIC_API_KEY

runner = client.beta.messages.tool_runner(
    model="claude-opus-5-5",
    max_tokens=16000,
    tools=buyer_tools,           # 或 merchant_tools
    messages=conversation_history,   # 从会话存储读出
)
for message in runner:
    yield message                # 流式回给前端
```

写操作示例（在工具函数里做确认门）：

```python
@beta_tool
def cancel_order(order_no: str) -> dict:
    """取消订单（会回滚库存）。仅当用户已明确确认时调用。"""
    # 返回结构化确认请求，不直接执行；真正执行走 /confirm 接口
    return {"action": "cancel_order", "order_no": order_no,
            "status": "pending_confirmation"}
```

> SDK 用法以当前安装版本为准（`tool_runner` 为 beta，`system`/缓存参数按官方文档核对）。

建议目录结构：

```
agent-service/
├── pyproject.toml
├── app/
│   ├── main.py              # FastAPI 应用与路由
│   ├── config.py            # ANTHROPIC_API_KEY、JAVA_BASE_URL
│   ├── auth.py              # JWT 透传 / contextvars
│   ├── agents/
│   │   ├── buyer.py         # 买家 system prompt + 工具
│   │   ├── merchant.py      # 卖家 system prompt + 工具
│   │   └── base.py          # 共享 runner、缓存、模型路由
│   ├── tools/
│   │   ├── catalog.py       # search_products / get_product / list_categories
│   │   ├── orders.py        # list/get/cancel/confirm/ship
│   │   └── backend_client.py# httpx 客户端
│   └── sessions.py          # 会话存储（Redis/DB）
```

## 10. 安全边界

- Agent 不碰支付、退款、库存的直接 SQL，全部走现有接口。
- 所有写操作必须人工确认，模型无直接改数据能力。
- 经营/审核类只读统计不开放给买家 Agent。
- 写操作工具在 Java 侧仍受现有店铺归属校验约束，即使模型尝试越权也会被后端拒绝。

## 11. 落地顺序

- **Phase 1**：搭 Python 服务骨架 + JWT 透传 + 卖家 Agent 的「商品上架草稿」（纯离线、风险最低）。
- **Phase 2**：买家 Agent 只读能力（搜索/商品/订单查询）+ 卖家经营分析。
- **Phase 3**：写操作接入（取消/发货/上架）+ 确认卡交互 + 全量缓存与成本优化。

## 12. 留给实现者的决策

- 会话存储选型（Redis vs 关系库）与过期策略。
- 确认卡交互的具体时序（pending_confirmation 的承载与 `/confirm` 接口契约）。
- 每个工具 input/output 的精确 JSON schema。
- 商品文案草稿的 Pydantic 输出模型字段。
- 是否引入 OpenTelemetry 观测 Agent 调用链路（有观测后端时再上）。
