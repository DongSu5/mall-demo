import pytest

from app.sessions import MemorySessionStore


@pytest.fixture()
def store():
    return MemorySessionStore()


def test_create_unique(store):
    assert store.create("u1", "buyer") != store.create("u1", "buyer")


def test_append_and_history(store):
    sid = store.create("u1", "buyer")
    store.append("u1", "buyer", sid, "user", "hi")
    store.append("u1", "buyer", sid, "assistant", "hello")
    assert store.history("u1", "buyer", sid) == [
        {"role": "user", "content": "hi"},
        {"role": "assistant", "content": "hello"},
    ]


def test_session_isolation(store):
    a, b = store.create("u1", "buyer"), store.create("u1", "buyer")
    store.append("u1", "buyer", a, "user", "a")
    assert store.history("u1", "buyer", b) == []


def test_cross_user_isolation(store):
    a = store.create("u1", "buyer")
    b = store.create("u2", "buyer")
    store.append("u1", "buyer", a, "user", "a")
    assert store.history("u2", "buyer", a) == []
    assert store.history("u1", "buyer", b) == []


def test_history_unknown_session(store):
    assert store.history("u1", "buyer", "nope") == []


def test_assistant_type_isolation(store):
    sid = store.create("u1", "buyer")
    store.append("u1", "buyer", sid, "user", "buyer msg")
    assert store.history("u1", "merchant", sid) == []


def test_list_sessions_metadata(store):
    sid = store.create("u1", "buyer")
    store.append("u1", "buyer", sid, "user", "帮我找杯子")
    store.append("u1", "buyer", sid, "assistant", "好的")
    sessions = store.list_sessions("u1", "buyer")
    assert len(sessions) == 1
    assert sessions[0]["session_id"] == sid
    assert sessions[0]["title"] == "帮我找杯子"
    assert sessions[0]["message_count"] == 2
    assert "updated_at" in sessions[0]


def test_list_sessions_filters_type(store):
    sid = store.create("u1", "buyer")
    store.append("u1", "buyer", sid, "user", "x")
    assert store.list_sessions("u1", "merchant") == []


def test_list_sessions_filters_user(store):
    sid = store.create("u1", "buyer")
    store.append("u1", "buyer", sid, "user", "x")
    assert store.list_sessions("u2", "buyer") == []


def test_list_sessions_title_fallback(store):
    sid = store.create("u1", "buyer")
    store.append("u1", "buyer", sid, "assistant", "only ai")
    assert store.list_sessions("u1", "buyer")[0]["title"] == ""


def test_delete_session(store):
    sid = store.create("u1", "buyer")
    store.append("u1", "buyer", sid, "user", "x")
    store.delete_session("u1", "buyer", sid)
    assert store.history("u1", "buyer", sid) == []
    assert store.list_sessions("u1", "buyer") == []


def test_delete_session_wrong_type_keeps(store):
    sid = store.create("u1", "buyer")
    store.append("u1", "buyer", sid, "user", "x")
    store.delete_session("u1", "merchant", sid)
    assert store.history("u1", "buyer", sid) == [{"role": "user", "content": "x"}]
