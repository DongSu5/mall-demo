"""鉴权辅助：token 的 contextvar 存取，以及从 JWT 解出 userId。

contextvar（线程/协程隔离的上下文变量）用来在「一次请求」内传递当前用户 token：
main.py 在处理请求时 set_token，工具函数里 get_token 取出，转发给 Java。
"""
import base64
import contextvars
import json

current_token: contextvars.ContextVar[str | None] = contextvars.ContextVar(
    "current_token", default=None
)


def set_token(token: str | None) -> None:
    current_token.set(token)


def get_token() -> str | None:
    return current_token.get()


def extract_user_id(token: str | None) -> str:
    """从 JWT 的 sub 声明解出 userId（只读，不校验签名）。"""
    if not token:
        return ""
    try:
        payload = token.split(".")[1]
        payload += "=" * (-len(payload) % 4)
        data = json.loads(base64.urlsafe_b64decode(payload))
        return str(data.get("sub", ""))
    except Exception:
        return ""
