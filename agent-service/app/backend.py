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

    def get(self, path: str, params: dict | None = None) -> dict:
        headers = {}
        token = get_token()
        if token:
            headers["Authorization"] = f"Bearer {token}"
        resp = self._client.get(path, params=params, headers=headers)
        resp.raise_for_status()
        return resp.json()


_client: BackendClient | None = None


def set_client(client: BackendClient) -> None:
    global _client
    _client = client


def get_client() -> BackendClient | None:
    return _client
