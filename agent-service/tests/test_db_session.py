import pytest

from app.sessions import DatabaseSessionStore

HOST, PORT, USER, PASSWORD, DB = "localhost", 3306, "mall_user", "mall_pass_2024", "mall"


def _db_available():
    try:
        import pymysql

        conn = pymysql.connect(
            host=HOST, port=PORT, user=USER, password=PASSWORD, database=DB, connect_timeout=2
        )
        conn.close()
        return True
    except Exception:
        return False


@pytest.mark.skipif(not _db_available(), reason="MySQL 不可用")
def test_database_store_roundtrip():
    store = DatabaseSessionStore(HOST, PORT, USER, PASSWORD, DB)
    sid = store.create("999999", "buyer")
    store.append("999999", "buyer", sid, "user", "hi")
    store.append("999999", "buyer", sid, "assistant", "hello")
    assert store.history("999999", "buyer", sid) == [
        {"role": "user", "content": "hi"},
        {"role": "assistant", "content": "hello"},
    ]
    # 清理测试数据
    with store._connect() as conn:
        with conn.cursor() as cur:
            cur.execute("DELETE FROM agent_session WHERE user_id=%s", (999999,))


@pytest.mark.skipif(not _db_available(), reason="MySQL 不可用")
def test_database_migration_adds_column():
    store = DatabaseSessionStore(HOST, PORT, USER, PASSWORD, DB)
    store._ensure_table()
    with store._connect() as conn:
        with conn.cursor() as cur:
            cur.execute(
                "SELECT COUNT(*) FROM information_schema.columns "
                "WHERE table_schema=%s AND table_name='agent_session' AND column_name='assistant_type'",
                (DB,),
            )
            assert cur.fetchone()["COUNT(*)"] == 1


@pytest.mark.skipif(not _db_available(), reason="MySQL 不可用")
def test_database_list_and_delete():
    store = DatabaseSessionStore(HOST, PORT, USER, PASSWORD, DB)
    sid = store.create("999998", "buyer")
    store.append("999998", "buyer", sid, "user", "帮我找杯子")
    store.append("999998", "buyer", sid, "assistant", "好的")
    sessions = store.list_sessions("999998", "buyer")
    assert [s["session_id"] for s in sessions] == [sid]
    assert sessions[0]["title"] == "帮我找杯子"
    assert sessions[0]["message_count"] == 2
    store.delete_session("999998", "buyer", sid)
    assert store.list_sessions("999998", "buyer") == []
    # 清理测试数据
    with store._connect() as conn:
        with conn.cursor() as cur:
            cur.execute("DELETE FROM agent_session WHERE user_id=%s", (999998,))
