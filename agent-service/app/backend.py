"""HTTP 客户端：agent 调用 Java 后端 REST 接口的唯一通道。

关键点——JWT 透传：工具函数执行时，从 contextvar 取出当前用户 token，
附到 Authorization 头转发给 Java。这样 Java 侧的登录鉴权、店铺归属校验、
订单状态机原样生效，agent 无需重复实现安全逻辑。
"""
import httpx

from app.auth import get_token


class BackendError(Exception):
    def __init__(self, message: str):
        super().__init__(message)
        self.message = message


def unwrap(resp: dict):
    if resp.get("code") == 200:
        return resp.get("data")
    raise BackendError(resp.get("message", "unknown"))


class BackendClient:
    def __init__(self, base_url: str, transport: httpx.BaseTransport | None = None):
        self._client = httpx.Client(base_url=base_url, transport=transport)

    def _headers(self) -> dict:
        headers = {}
        token = get_token()
        if token:
            headers["Authorization"] = f"Bearer {token}"
        return headers

    def get(self, path: str, params: dict | None = None) -> dict:
        resp = self._client.get(path, params=params, headers=self._headers())
        resp.raise_for_status()
        return resp.json()

    def post(self, path: str, json: dict | None = None) -> dict:
        resp = self._client.post(path, json=json, headers=self._headers())
        resp.raise_for_status()
        return resp.json()

    def put(self, path: str, json: dict | None = None) -> dict:
        resp = self._client.put(path, json=json, headers=self._headers())
        resp.raise_for_status()
        return resp.json()

    def delete(self, path: str) -> dict:
        resp = self._client.delete(path, headers=self._headers())
        resp.raise_for_status()
        return resp.json()


_client: BackendClient | None = None


def set_client(client: BackendClient) -> None:
    global _client
    _client = client


def get_client() -> BackendClient | None:
    return _client
