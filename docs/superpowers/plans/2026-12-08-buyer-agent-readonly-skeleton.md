# 买家端 Agent（只读骨架）Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 落地买家端 Agent 的只读骨架——一个 Python FastAPI 服务，暴露 `POST /chat`，内置 6 个只读工具（搜索/商品详情/分类/购物车/订单列表/订单详情），通过 JWT 透传调用现有 Java 后端。

**Architecture:** 新增独立 `agent-service/` 目录。工具为 `@beta_tool` 装饰的薄封装，业务逻辑为可注入 `BackendClient` 的纯函数；`BackendClient` 用 httpx 转发请求并透传 `Authorization` 头；Agent 执行体 `run_buyer_agent` 用 `client.beta.messages.tool_runner`。本里程碑不真正调用模型、不连真实后端，全部用 mock 验证。

**Tech Stack:** Python 3.10+、FastAPI、httpx、`anthropic` SDK、pytest。

**Spec:** [2026-12-08-buyer-merchant-agent-design.md](../specs/2026-12-08-buyer-merchant-agent-design.md)

## Global Constraints

- Python 3.10+（`anthropic` 的 `beta_tool` 与 MCP 助手要求 3.10+）。
- 模型默认 `claude-opus-5-5`；本里程碑仅作为 config 默认值，不真正调用。
- 数据访问仅走 Java 现有 `/api/**`，JWT 透传；禁止直连 MySQL、禁止放开 SQL。
- 统一响应信封 `{code, message, data}`，成功码 `code == 200`；分页 `{records, total, current, size}`。
- 只读工具集（6 个）：`search_products` / `get_product_detail` / `list_categories` / `get_cart` / `list_orders` / `get_order_detail`。
- 本里程碑不做：写操作、Vue 前端、真实模型/真实后端联调。
- 代码在 `agent-service/app/`，测试在 `agent-service/tests/`。

## Review Focus

以下 5 类输入/失效模式是规格隐含但任务测试之外最可能出问题的，每个都绑定到所属任务的测试：

1. 后端返回非 200 业务码（401 未登录、4003 订单不存在等）→ `unwrap` 必须抛 `BackendError`，不得返回 null 或静默吞掉。→ Task 2 的 `test_unwrap_business_error`。
2. 未带 `Authorization` 头或 token 为空 → `/chat` 必须返回 401，且后续后端调用不得出现 `Bearer None`。→ Task 2 的 `test_get_without_token_no_auth_header` + Task 5 的 `test_chat_missing_token_401`。
3. `search_products` / `list_orders` 的可选参数为 `None` 时 → 不得出现在 query 中。→ Task 3 的 `test_search_products_params`。
4. 会话隔离：两个 `session_id` 的历史互不串扰；无 `session_id` 时新建并回传。→ Task 4 的 `test_session_isolation` + Task 5 的 `test_chat_reuses_session`。
5. 后端 `code == 200` 但 `data` 缺失或为 null → 工具返回 `None` 而非抛 `KeyError`。→ Task 2 的 `test_unwrap_missing_data`。

---

### Task 1: 项目脚手架 + 配置 + 鉴权上下文

**Files:**
- Create: `agent-service/pyproject.toml`
- Create: `agent-service/app/__init__.py`
- Create: `agent-service/app/config.py`
- Create: `agent-service/app/auth.py`
- Test: `agent-service/tests/test_config.py`
- Test: `agent-service/tests/test_auth.py`

**Interfaces:**
- Produces:
  - `config.Settings`（frozen dataclass）：`java_base_url: str`、`model: str`、`anthropic_api_key: str | None`
  - `config.load_settings() -> Settings`（读 `JAVA_BASE_URL`、`ANTHROPIC_API_KEY` 环境变量，缺省 `http://localhost:8080` / `claude-opus-5-5` / `None`）
  - `auth.current_token: ContextVar[str | None]`
  - `auth.set_token(token: str) -> None`、`auth.get_token() -> str | None`

`pyproject.toml` 依赖：`fastapi`、`uvicorn[standard]`、`httpx`、`anthropic`、`pydantic`；dev 依赖 `pytest`。

- [ ] **Step 1: 写失败测试** `tests/test_config.py` 与 `tests/test_auth.py`

```python
def test_load_settings_defaults():
    s = load_settings()
    assert s.java_base_url == "http://localhost:8080"
    assert s.model == "claude-opus-5-5"
    assert s.anthropic_api_key is None

def test_load_settings_from_env(monkeypatch):
    monkeypatch.setenv("JAVA_BASE_URL", "http://x:9999")
    monkeypatch.setenv("ANTHROPIC_API_KEY", "sk-test")
    s = load_settings()
    assert s.java_base_url == "http://x:9999"
    assert s.anthropic_api_key == "sk-test"

def test_token_roundtrip():
    set_token("abc")
    assert get_token() == "abc"

def test_token_default_none():
    assert get_token() is None
```

- [ ] **Step 2: 运行测试确认失败**

Run: `cd agent-service && python -m pytest tests/test_config.py tests/test_auth.py -v`
Expected: FAIL（`ModuleNotFoundError: app` / import 错误）

- [ ] **Step 3: 实现 `config.py` 与 `auth.py`**

`config.py` 用 `@dataclass(frozen=True)` 定义 `Settings`，`load_settings()` 用 `os.environ.get`。`auth.py` 用 `contextvars.ContextVar("current_token", default=None)` + 两个赋值/取值函数。

- [ ] **Step 4: 运行测试确认通过**

Run: `python -m pytest tests/test_config.py tests/test_auth.py -v`
Expected: PASS

- [ ] **Step 5: Commit**（仅当用户要求提交时执行）

```bash
git add agent-service/pyproject.toml agent-service/app/__init__.py agent-service/app/config.py agent-service/app/auth.py agent-service/tests/test_config.py agent-service/tests/test_auth.py
git commit -m "feat(agent): scaffold python service with config and auth context"
```

---

### Task 2: 后端客户端 + 信封解包

**Files:**
- Create: `agent-service/app/backend.py`
- Test: `agent-service/tests/test_backend.py`

**Interfaces:**
- Produces:
  - `backend.BackendError(Exception)`：带 `.message: str`
  - `backend.unwrap(resp: dict) -> Any`：`code == 200` 时返回 `resp.get("data")`，否则 `raise BackendError(resp.get("message", "unknown"))`
  - `backend.BackendClient(base_url: str, transport: httpx.BaseTransport | None = None)`，方法 `get(path: str, params: dict | None = None) -> dict`：加 `Authorization: Bearer <get_token()>`（token 为 None 则不加），`resp.raise_for_status()` 后返回 `resp.json()`
  - `backend.get_client() -> BackendClient`、`backend.set_client(client: BackendClient) -> None`

- Consumes: `auth.get_token`

- [ ] **Step 1: 写失败测试** `tests/test_backend.py`

```python
import httpx
from app.backend import BackendClient, BackendError, unwrap

def test_unwrap_success():
    assert unwrap({"code": 200, "message": "ok", "data": {"x": 1}}) == {"x": 1}

def test_unwrap_missing_data():
    assert unwrap({"code": 200, "message": "ok"}) is None

def test_unwrap_business_error():
    with pytest.raises(BackendError, match="订单不存在"):
        unwrap({"code": 4003, "message": "订单不存在", "data": None})

def handler(request: httpx.Request) -> httpx.Response:
    return httpx.Response(200, json={"code": 200, "message": "ok", "data": {"echo": request.url.query.decode()}})

def test_get_adds_auth_header_and_query():
    set_token("tok123")
    c = BackendClient("http://x", transport=httpx.MockTransport(handler))
    data = c.get("/api/products", params={"keyword": "杯", "current": 1, "size": 12})
    assert data["echo"] == "keyword=%E6%9D%AF&current=1&size=12"  # 以实际 urlencode 为准

def test_get_without_token_no_auth_header():
    set_token(None)
    c = BackendClient("http://x", transport=httpx.MockTransport(handler))
    c.get("/api/products")
    # handler 断言：request.headers 无 "authorization"

def test_get_http_error_raises():
    def err(request):
        return httpx.Response(500, json={})
    c = BackendClient("http://x", transport=httpx.MockTransport(err))
    with pytest.raises(httpx.HTTPStatusError):
        c.get("/api/products")
```

> 注：`test_get_without_token_no_auth_header` 与 `test_get_adds_auth_header_and_query` 需在 handler 里断言 `request.headers.get("authorization")`，实现时把断言写进 handler 捕获。

- [ ] **Step 2: 运行测试确认失败**

Run: `python -m pytest tests/test_backend.py -v`
Expected: FAIL（`ModuleNotFoundError: app.backend`）

- [ ] **Step 3: 实现 `backend.py`**

`BackendClient.get` 用 `httpx.Client(base_url=self.base_url, transport=self.transport)` 发起 GET；`set_client` 用模块级单例 + 可变引用（本里程碑无需线程安全）。

- [ ] **Step 4: 运行测试确认通过**

Run: `python -m pytest tests/test_backend.py -v`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add agent-service/app/backend.py agent-service/tests/test_backend.py
git commit -m "feat(agent): backend client with jwt passthrough and envelope unwrap"
```

---

### Task 3: 只读工具 + 注册表

**Files:**
- Create: `agent-service/app/tools/__init__.py`
- Create: `agent-service/app/tools/catalog.py`
- Create: `agent-service/app/tools/orders.py`
- Create: `agent-service/app/tools/cart.py`
- Test: `agent-service/tests/test_tools.py`

**Interfaces:**
- Produces（每个工具 = 纯函数 `_xxx(client, ...)` + `@beta_tool` 薄封装 `xxx(...)`）：

| 纯函数 | @beta_tool 封装 |
|---|---|
| `catalog._search_products(client, keyword, category_id, min_price, max_price, sort, page, size) -> dict` | `catalog.search_products(keyword, category_id=None, min_price=None, max_price=None, sort="latest", page=1, size=12)` |
| `catalog._get_product_detail(client, product_id) -> dict` | `catalog.get_product_detail(product_id: int)` |
| `catalog._list_categories(client) -> dict` | `catalog.list_categories()` |
| `orders._list_orders(client, status, page, size) -> dict` | `orders.list_orders(status=None, page=1, size=10)` |
| `orders._get_order_detail(client, order_id) -> dict` | `orders.get_order_detail(order_id: int)` |
| `cart._get_cart(client) -> dict` | `cart.get_cart()` |

- `tools.BUYER_TOOLS: list` —— 上述 6 个 `@beta_tool` 封装组成的列表。

- Consumes: `backend.unwrap`、`backend.get_client`、`backend.BackendClient`

参数映射（纯函数内部）：
- `search_products`：GET `/api/products`，query = `keyword, categoryId, minPrice, maxPrice, sort, current(=page), size`，`None` 值不放入 query。
- `get_product_detail`：GET `/api/products/{product_id}`
- `list_categories`：GET `/api/categories`
- `list_orders`：GET `/api/orders`，query = `status, current(=page), size`，`status` 为 `None` 不放入。
- `get_order_detail`：GET `/api/orders/{order_id}`
- `get_cart`：GET `/api/cart`

- [ ] **Step 1: 写失败测试** `tests/test_tools.py`（用 FakeClient 记录 path/params 并返回信封）

```python
class FakeClient:
    def __init__(self, data): self.data = data; self.calls = []
    def get(self, path, params=None):
        self.calls.append((path, params))
        return {"code": 200, "message": "ok", "data": self.data}

def test_search_products_params():
    f = FakeClient({"records": [], "total": 0, "current": 1, "size": 12})
    _search_products(f, "杯", None, None, None, "latest", 1, 12)
    path, params = f.calls[0]
    assert path == "/api/products"
    assert params == {"keyword": "杯", "sort": "latest", "current": 1, "size": 12}  # 无 None 键

def test_search_products_returns_data():
    f = FakeClient({"records": [{"id": 1}], "total": 1, "current": 1, "size": 12})
    assert _search_products(f, "杯", None, None, None, "latest", 1, 12) == f.data

def test_get_product_detail():
    f = FakeClient({"id": 1, "name": "杯"})
    assert _get_product_detail(f, 1) == f.data
    assert f.calls[0][0] == "/api/products/1"

def test_list_categories(): ...
def test_get_cart(): ...
def test_list_orders_defaults():
    f = FakeClient({"records": [], "total": 0, "current": 1, "size": 10})
    _list_orders(f, None, 1, 10)
    assert f.calls[0] == ("/api/orders", {"current": 1, "size": 10})
def test_get_order_detail():
    f = FakeClient({"id": 100})
    assert _get_order_detail(f, 100) == f.data
    assert f.calls[0][0] == "/api/orders/100"
```

- [ ] **Step 2: 运行测试确认失败**

Run: `python -m pytest tests/test_tools.py -v`
Expected: FAIL（`ModuleNotFoundError: app.tools`）

- [ ] **Step 3: 实现三个工具模块 + `tools/__init__.py`**

每个纯函数：`return unwrap(client.get(path, params=...))`；每个 `@beta_tool` 封装：`return _xxx(get_client(), ...)`，docstring 写清「何时调用」与参数含义。`__init__.py` 导出 `BUYER_TOOLS`。

- [ ] **Step 4: 运行测试确认通过**

Run: `python -m pytest tests/test_tools.py -v`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add agent-service/app/tools agent-service/tests/test_tools.py
git commit -m "feat(agent): six read-only buyer tools"
```

---

### Task 4: 会话存储

**Files:**
- Create: `agent-service/app/sessions.py`
- Test: `agent-service/tests/test_sessions.py`

**Interfaces:**
- Produces:
  - `sessions.SessionStore`：`create() -> str`、`append(session_id: str, role: str, content: str) -> None`、`history(session_id: str) -> list[dict]`（元素 `{"role", "content"}`，按插入顺序）
  - `sessions.store: SessionStore`（模块级单例）

- [ ] **Step 1: 写失败测试** `tests/test_sessions.py`

```python
def test_create_unique():
    assert store.create() != store.create()

def test_append_and_history():
    sid = store.create()
    store.append(sid, "user", "hi")
    store.append(sid, "assistant", "hello")
    assert store.history(sid) == [{"role": "user", "content": "hi"},
                                  {"role": "assistant", "content": "hello"}]

def test_session_isolation():
    a, b = store.create(), store.create()
    store.append(a, "user", "a")
    assert store.history(b) == []

def test_history_unknown_session():
    assert store.history("nope") == []
```

- [ ] **Step 2: 运行测试确认失败**

Run: `python -m pytest tests/test_sessions.py -v`
Expected: FAIL（`ModuleNotFoundError: app.sessions`）

- [ ] **Step 3: 实现 `sessions.py`**（内存 `dict[str, list[dict]]`，`uuid4().hex` 作 id）

- [ ] **Step 4: 运行测试确认通过**

Run: `python -m pytest tests/test_sessions.py -v`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add agent-service/app/sessions.py agent-service/tests/test_sessions.py
git commit -m "feat(agent): in-memory session store"
```

---

### Task 5: 买家 Agent 定义 + FastAPI 端点

**Files:**
- Create: `agent-service/app/agent.py`
- Create: `agent-service/app/main.py`
- Test: `agent-service/tests/test_api.py`

**Interfaces:**
- Produces:
  - `agent.BUYER_SYSTEM_PROMPT: str`（内容见设计文档第 6 节「system prompt 要点」）
  - `agent.run_buyer_agent(messages: list[dict], model: str = "claude-opus-5-5") -> str`（真实实现用 `client.beta.messages.tool_runner`，`tools=BUYER_TOOLS`；本里程碑不调用，端点测试里被 monkeypatch）
  - `main.create_app() -> FastAPI`；路由 `POST /chat`，请求体 `{"session_id": str | None, "message": str}`，请求头 `Authorization: Bearer <jwt>`，响应 `{"session_id": str, "reply": str}`

- Consumes: `sessions.store`、`auth.set_token`、`agent.run_buyer_agent`、`config.load_settings`

端点逻辑：依赖读取 `Authorization` 头 → `set_token`；`session_id` 为空则 `store.create()`；`store.append(sid, "user", message)` → `history = store.history(sid)` → `reply = run_buyer_agent(history, settings.model)` → `store.append(sid, "assistant", reply)` → 返回。

- [ ] **Step 1: 写失败测试** `tests/test_api.py`（monkeypatch `run_buyer_agent` 返回固定串；`fastapi.testclient.TestClient`）

```python
def test_chat_returns_reply(client, monkeypatch):
    monkeypatch.setattr("app.agent.run_buyer_agent", lambda messages, model="": "脚本回复")
    r = client.post("/chat", json={"message": "帮我找杯子"},
                    headers={"Authorization": "Bearer tok"})
    assert r.status_code == 200
    assert r.json()["reply"] == "脚本回复"
    assert r.json()["session_id"]

def test_chat_reuses_session(client, monkeypatch):
    seen = {}
    def fake(messages, model=""):
        seen["n"] = len(messages); return "ok"
    monkeypatch.setattr("app.agent.run_buyer_agent", fake)
    sid = client.post("/chat", json={"message": "a"}, headers={"Authorization": "Bearer tok"}).json()["session_id"]
    client.post("/chat", json={"session_id": sid, "message": "b"}, headers={"Authorization": "Bearer tok"})
    assert seen["n"] == 2  # 第二次历史含 user+assistant+user

def test_chat_missing_token_401(client):
    r = client.post("/chat", json={"message": "hi"})
    assert r.status_code == 401

def test_chat_missing_message_422(client):
    r = client.post("/chat", json={}, headers={"Authorization": "Bearer tok"})
    assert r.status_code == 422
```

- [ ] **Step 2: 运行测试确认失败**

Run: `python -m pytest tests/test_api.py -v`
Expected: FAIL（`ModuleNotFoundError: app.main`）

- [ ] **Step 3: 实现 `agent.py` 与 `main.py`**

`agent.py`：`BUYER_SYSTEM_PROMPT` 常量 + `run_buyer_agent`（真实 tool_runner 调用，`max_tokens=16000`）。`main.py`：`create_app()` 组装路由与依赖，`load_settings()` 读配置；`uvicorn` 启动入口。

- [ ] **Step 4: 运行测试确认通过**

Run: `python -m pytest tests/test_api.py -v`
Expected: PASS

- [ ] **Step 5: 全量测试 + Commit**

Run: `python -m pytest tests/ -v`（全部 5 个测试文件通过）
Commit:

```bash
git add agent-service/app/agent.py agent-service/app/main.py agent-service/tests/test_api.py
git commit -m "feat(agent): buyer agent definition and /chat endpoint"
```

---

## Self-Review 备注

- 规格覆盖：只读骨架的 6 个工具、JWT 透传、会话、`/chat` 端点均有对应任务；写操作/前端/真实联调明确列为非目标。
- 真实 `run_buyer_agent` 的 tool_runner 循环不在本里程碑用自动化测试覆盖（无 API Key），记为已知缺口，留待「接入真实 Key 的集成冒烟」里程碑。
