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
    sid = store.create("999999")
    store.append("999999", sid, "user", "hi")
    store.append("999999", sid, "assistant", "hello")
    assert store.history("999999", sid) == [
        {"role": "user", "content": "hi"},
        {"role": "assistant", "content": "hello"},
    ]
    # 清理测试数据
    with store._connect() as conn:
        with conn.cursor() as cur:
            cur.execute("DELETE FROM agent_session WHERE user_id=%s", (999999,))
