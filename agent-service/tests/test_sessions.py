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
