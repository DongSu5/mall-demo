import json

import httpx
import pytest

from app.auth import current_token, set_token
from app.backend import BackendClient, BackendError, unwrap


@pytest.fixture(autouse=True)
def _reset_token():
    yield
    current_token.set(None)


def test_unwrap_success():
    assert unwrap({"code": 200, "message": "ok", "data": {"x": 1}}) == {"x": 1}


def test_unwrap_missing_data():
    assert unwrap({"code": 200, "message": "ok"}) is None


def test_unwrap_business_error():
    with pytest.raises(BackendError, match="订单不存在"):
        unwrap({"code": 4003, "message": "订单不存在", "data": None})


def test_get_adds_auth_header_and_query():
    set_token("tok123")
    captured = {}

    def handler(request: httpx.Request) -> httpx.Response:
        captured["auth"] = request.headers.get("authorization")
        captured["params"] = request.url.params
        return httpx.Response(200, json={"code": 200, "message": "ok", "data": {}})

    c = BackendClient("http://x", transport=httpx.MockTransport(handler))
    c.get("/api/products", params={"keyword": "杯", "current": 1, "size": 12})

    assert captured["auth"] == "Bearer tok123"
    assert captured["params"].get("keyword") == "杯"
    assert captured["params"].get("current") == "1"
    assert captured["params"].get("size") == "12"


def test_get_without_token_no_auth_header():
    set_token(None)
    captured = {}

    def handler(request: httpx.Request) -> httpx.Response:
        captured["auth"] = request.headers.get("authorization")
        return httpx.Response(200, json={"code": 200, "message": "ok", "data": {}})

    c = BackendClient("http://x", transport=httpx.MockTransport(handler))
    c.get("/api/products")

    assert captured["auth"] is None


def test_get_http_error_raises():
    def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(500, json={})

    c = BackendClient("http://x", transport=httpx.MockTransport(handler))
    with pytest.raises(httpx.HTTPStatusError):
        c.get("/api/products")


def test_post_adds_auth_and_json_body():
    set_token("tok123")
    captured = {}

    def handler(request: httpx.Request) -> httpx.Response:
        captured["method"] = request.method
        captured["auth"] = request.headers.get("authorization")
        captured["json"] = json.loads(request.content)
        return httpx.Response(200, json={"code": 200, "message": "ok", "data": {"id": 1}})

    c = BackendClient("http://x", transport=httpx.MockTransport(handler))
    result = c.post("/api/merchant/products", json={"name": "杯", "categoryId": 1})

    assert captured["method"] == "POST"
    assert captured["auth"] == "Bearer tok123"
    assert captured["json"] == {"name": "杯", "categoryId": 1}
    assert result["data"] == {"id": 1}


def test_put_adds_auth_and_json_body():
    set_token("tok123")
    captured = {}

    def handler(request: httpx.Request) -> httpx.Response:
        captured["method"] = request.method
        captured["auth"] = request.headers.get("authorization")
        captured["json"] = json.loads(request.content)
        return httpx.Response(200, json={"code": 200, "message": "ok", "data": {"id": 2}})

    c = BackendClient("http://x", transport=httpx.MockTransport(handler))
    c.put("/api/merchant/products/2", json={"name": "杯"})

    assert captured["method"] == "PUT"
    assert captured["auth"] == "Bearer tok123"
    assert captured["json"] == {"name": "杯"}


def test_delete_adds_auth_without_body():
    set_token("tok123")
    captured = {}

    def handler(request: httpx.Request) -> httpx.Response:
        captured["method"] = request.method
        captured["auth"] = request.headers.get("authorization")
        return httpx.Response(200, json={"code": 200, "message": "ok", "data": None})

    c = BackendClient("http://x", transport=httpx.MockTransport(handler))
    c.delete("/api/merchant/products/3")

    assert captured["method"] == "DELETE"
    assert captured["auth"] == "Bearer tok123"
