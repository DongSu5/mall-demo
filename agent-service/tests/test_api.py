import pytest
from fastapi.testclient import TestClient

from app.main import create_app
from app.sessions import MemorySessionStore


@pytest.fixture()
def client():
    return TestClient(create_app(store=MemorySessionStore()))


def test_chat_returns_reply(client, monkeypatch):
    monkeypatch.setattr("app.agent.run_buyer_agent", lambda messages, model="": "脚本回复")
    r = client.post("/chat", json={"message": "帮我找杯子"},
                    headers={"Authorization": "Bearer tok"})
    assert r.status_code == 200
    body = r.json()
    assert body["reply"] == "脚本回复"
    assert body["session_id"]


def test_chat_reuses_session(client, monkeypatch):
    captured = {}

    def fake(messages, model=""):
        captured["messages"] = messages
        return "ok"

    monkeypatch.setattr("app.agent.run_buyer_agent", fake)
    sid = client.post("/chat", json={"message": "a"},
                      headers={"Authorization": "Bearer tok"}).json()["session_id"]
    client.post("/chat", json={"session_id": sid, "message": "b"},
                headers={"Authorization": "Bearer tok"})
    # 第二轮时历史应为 user + assistant + user 共 3 条
    assert [m["role"] for m in captured["messages"]] == ["user", "assistant", "user"]
    assert captured["messages"][-1]["content"] == "b"


def test_chat_missing_token_401(client):
    r = client.post("/chat", json={"message": "hi"})
    assert r.status_code == 401


def test_chat_missing_message_422(client):
    r = client.post("/chat", json={}, headers={"Authorization": "Bearer tok"})
    assert r.status_code == 422


def test_create_app_wires_backend_client():
    from app.backend import BackendClient, get_client, set_client

    set_client(None)
    create_app()
    assert isinstance(get_client(), BackendClient)


def test_chat_merchant_returns_reply(client, monkeypatch):
    monkeypatch.setattr("app.agent.run_merchant_agent", lambda messages, model="": "商家回复")
    r = client.post("/chat/merchant", json={"message": "本店待发货订单"},
                    headers={"Authorization": "Bearer tok"})
    assert r.status_code == 200
    assert r.json()["reply"] == "商家回复"


def test_chat_merchant_missing_token_401(client):
    r = client.post("/chat/merchant", json={"message": "hi"})
    assert r.status_code == 401
