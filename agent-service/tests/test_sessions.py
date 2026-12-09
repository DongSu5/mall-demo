from app.sessions import store


def test_create_unique():
    assert store.create() != store.create()


def test_append_and_history():
    sid = store.create()
    store.append(sid, "user", "hi")
    store.append(sid, "assistant", "hello")
    assert store.history(sid) == [
        {"role": "user", "content": "hi"},
        {"role": "assistant", "content": "hello"},
    ]


def test_session_isolation():
    a, b = store.create(), store.create()
    store.append(a, "user", "a")
    assert store.history(b) == []


def test_history_unknown_session():
    assert store.history("nope") == []
