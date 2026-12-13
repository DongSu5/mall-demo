from fastapi import Depends, FastAPI, Header, HTTPException
from pydantic import BaseModel

from app import agent, sessions
from app.auth import extract_user_id, set_token
from app.backend import BackendClient, set_client
from app.config import load_settings


class ChatRequest(BaseModel):
    session_id: str | None = None
    message: str


class ChatResponse(BaseModel):
    session_id: str
    reply: str


def require_token(authorization: str | None = Header(default=None)) -> str:
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="未登录或登录已过期")
    token = authorization[len("Bearer "):].strip()
    if not token:
        raise HTTPException(status_code=401, detail="未登录或登录已过期")
    return token


def create_app(store=None) -> FastAPI:
    app = FastAPI()
    settings = load_settings()
    set_client(BackendClient(settings.java_base_url))
    session_store = store or sessions.store

    def run_chat(req: ChatRequest, token: str, run_fn) -> ChatResponse:
        user_id = extract_user_id(token)
        sid = req.session_id or session_store.create(user_id)
        session_store.append(user_id, sid, "user", req.message)
        history = session_store.history(user_id, sid)
        set_token(token)
        try:
            reply = run_fn(history, settings.model)
        finally:
            set_token(None)
        session_store.append(user_id, sid, "assistant", reply)
        return ChatResponse(session_id=sid, reply=reply)

    @app.post("/chat", response_model=ChatResponse)
    def chat(req: ChatRequest, token: str = Depends(require_token)):
        return run_chat(req, token, agent.run_buyer_agent)

    @app.post("/chat/merchant", response_model=ChatResponse)
    def chat_merchant(req: ChatRequest, token: str = Depends(require_token)):
        return run_chat(req, token, agent.run_merchant_agent)

    return app


app = create_app()
