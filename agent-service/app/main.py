"""FastAPI 入口：对外暴露买家、卖家两个聊天接口。

一次聊天请求的完整链路（自顶向下）：
  前端(ShopAssistant / MerchantAssistant)
    └─ POST /chat 或 /chat/merchant，带 Authorization: Bearer <JWT>
        1. require_token  校验并取出 JWT
        2. run_chat       按 userId 读取/写入会话历史（存在 MySQL）
        3. agent.run_xxx_agent  调用大模型（DeepSeek）+ 工具，得到回复
"""
from fastapi import Depends, FastAPI, Header, HTTPException
from pydantic import BaseModel

from app import agent, sessions
from app.auth import extract_user_id, set_token
from app.backend import BackendClient, set_client
from app.config import load_settings


class ChatRequest(BaseModel):
    session_id: str | None = None  # 为空则新建会话，否则续接已有会话
    message: str


class ChatResponse(BaseModel):
    session_id: str  # 回传会话 id，前端下次携带以保持多轮上下文
    reply: str


def require_token(authorization: str | None = Header(default=None)) -> str:
    """从请求头取出 Bearer token，缺失或格式不对直接 401。"""
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="未登录或登录已过期")
    token = authorization[len("Bearer "):].strip()
    if not token:
        raise HTTPException(status_code=401, detail="未登录或登录已过期")
    return token


def create_app(store=None) -> FastAPI:
    """创建 FastAPI 应用；store 可注入（生产用 MySQL，测试用内存实现）。"""
    app = FastAPI()
    settings = load_settings()
    # 全局注册后端 HTTP 客户端，工具函数通过 get_client() 取用
    set_client(BackendClient(settings.java_base_url))
    session_store = store or sessions.store

    def run_chat(req: ChatRequest, token: str, run_fn, assistant_type: str) -> ChatResponse:
        """买家/卖家共用的聊天处理逻辑，run_fn 决定跑哪个 Agent，assistant_type 区分会话。"""
        user_id = extract_user_id(token)  # 从 JWT 解出 userId，用于会话隔离
        sid = req.session_id or session_store.create(user_id, assistant_type)  # 无会话则新建
        session_store.append(user_id, assistant_type, sid, "user", req.message)  # 记录用户消息
        history = session_store.history(user_id, assistant_type, sid)  # 取出历史给模型
        set_token(token)  # 写入 contextvar，供工具层透传 JWT 给 Java
        try:
            reply = run_fn(history, settings.model)
        finally:
            set_token(None)  # 清理 contextvar，避免串到别的请求
        session_store.append(user_id, assistant_type, sid, "assistant", reply)  # 记录模型回复
        return ChatResponse(session_id=sid, reply=reply)

    @app.post("/chat", response_model=ChatResponse)
    def chat(req: ChatRequest, token: str = Depends(require_token)):
        return run_chat(req, token, agent.run_buyer_agent, "buyer")

    @app.post("/chat/merchant", response_model=ChatResponse)
    def chat_merchant(req: ChatRequest, token: str = Depends(require_token)):
        return run_chat(req, token, agent.run_merchant_agent, "merchant")

    @app.get("/chat/sessions")
    def list_buyer_sessions(token: str = Depends(require_token)):
        return session_store.list_sessions(extract_user_id(token), "buyer")

    @app.get("/chat/merchant/sessions")
    def list_merchant_sessions(token: str = Depends(require_token)):
        return session_store.list_sessions(extract_user_id(token), "merchant")

    @app.get("/chat/sessions/{session_id}/messages")
    def get_buyer_session_messages(session_id: str, token: str = Depends(require_token)):
        return session_store.history(extract_user_id(token), "buyer", session_id)

    @app.get("/chat/merchant/sessions/{session_id}/messages")
    def get_merchant_session_messages(session_id: str, token: str = Depends(require_token)):
        return session_store.history(extract_user_id(token), "merchant", session_id)

    @app.delete("/chat/sessions/{session_id}")
    def delete_buyer_session(session_id: str, token: str = Depends(require_token)):
        session_store.delete_session(extract_user_id(token), "buyer", session_id)
        return {"ok": True}

    @app.delete("/chat/merchant/sessions/{session_id}")
    def delete_merchant_session(session_id: str, token: str = Depends(require_token)):
        session_store.delete_session(extract_user_id(token), "merchant", session_id)
        return {"ok": True}

    return app


app = create_app()
