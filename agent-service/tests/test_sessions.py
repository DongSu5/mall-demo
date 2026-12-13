import pytest

from app.sessions import MemorySessionStore


@pytest.fixture()
def store():
    return MemorySessionStore()


def test_create_unique(store):
    assert store.create("u1") != store.create("u1")


def test_append_and_history(store):
    sid = store.create("u1")
    store.append("u1", sid, "user", "hi")
    store.append("u1", sid, "assistant", "hello")
    assert store.history("u1", sid) == [
        {"role": "user", "content": "hi"},
        {"role": "assistant", "content": "hello"},
    ]


def test_session_isolation(store):
    a, b = store.create("u1"), store.create("u1")
    store.append("u1", a, "user", "a")
    assert store.history("u1", b) == []


def test_cross_user_isolation(store):
    a = store.create("u1")
    b = store.create("u2")
    store.append("u1", a, "user", "a")
    assert store.history("u2", a) == []
    assert store.history("u1", b) == []


def test_history_unknown_session(store):
    assert store.history("u1", "nope") == []
