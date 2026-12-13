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


@pytest.mark.skipif(not _db_available(), reason="MySQL 不可用")
def test_database_migration_alters_existing_table():
    store = DatabaseSessionStore(HOST, PORT, USER, PASSWORD, DB)
    store._ensure_table()  # 确保表存在，再构造「旧结构」场景
    try:
        # 把现存表改名保存，重建一张无 assistant_type 列的旧结构表并插入一行
        with store._connect() as conn:
            with conn.cursor() as cur:
                cur.execute("RENAME TABLE agent_session TO agent_session_backup")
                cur.execute(
                    "CREATE TABLE agent_session ("
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY,"
                    "user_id BIGINT NOT NULL,"
                    "session_id VARCHAR(64) NOT NULL,"
                    "role VARCHAR(16) NOT NULL,"
                    "content MEDIUMTEXT NOT NULL,"
                    "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    "KEY idx_user_session (user_id, session_id, id)"
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
                )
                cur.execute(
                    "INSERT INTO agent_session (user_id, session_id, role, content) "
                    "VALUES (999997, 'legacy-sid', 'user', '旧会话消息')"
                )
        # 触发迁移：旧表无列，应走 ALTER 分支
        store._table_ready = False
        store._ensure_table()
        with store._connect() as conn:
            with conn.cursor() as cur:
                cur.execute(
                    "SELECT COUNT(*) FROM information_schema.columns "
                    "WHERE table_schema=%s AND table_name='agent_session' AND column_name='assistant_type'",
                    (DB,),
                )
                assert cur.fetchone()["COUNT(*)"] == 1
                cur.execute(
                    "SELECT assistant_type, content FROM agent_session WHERE user_id=999997"
                )
                row = cur.fetchone()
                assert row is not None
                assert row["assistant_type"] == "buyer"
                assert row["content"] == "旧会话消息"
    finally:
        # 恢复原表，避免影响其他测试
        with store._connect() as conn:
            with conn.cursor() as cur:
                cur.execute("DROP TABLE IF EXISTS agent_session")
                cur.execute("RENAME TABLE agent_session_backup TO agent_session")
