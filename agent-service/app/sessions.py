import time
import uuid

import pymysql

from app.config import load_settings


class SessionStore:
    """会话存储接口：按 userId 隔离。"""

    def create(self, user_id: str, assistant_type: str) -> str:
        raise NotImplementedError

    def append(self, user_id: str, assistant_type: str, session_id: str, role: str, content: str) -> None:
        raise NotImplementedError

    def history(self, user_id: str, assistant_type: str, session_id: str) -> list[dict]:
        raise NotImplementedError

    def list_sessions(self, user_id: str, assistant_type: str) -> list[dict]:
        raise NotImplementedError

    def delete_session(self, user_id: str, assistant_type: str, session_id: str) -> None:
        raise NotImplementedError


class MemorySessionStore(SessionStore):
    """进程内字典存储（测试用）。"""

    def __init__(self):
        self._sessions: dict[tuple[str, str], dict[str, list[dict]]] = {}

    def create(self, user_id, assistant_type):
        sid = uuid.uuid4().hex
        self._sessions.setdefault((user_id, assistant_type), {})[sid] = []
        return sid

    def append(self, user_id, assistant_type, session_id, role, content):
        self._sessions.setdefault((user_id, assistant_type), {}).setdefault(session_id, []).append(
            {"role": role, "content": content, "ts": time.time()}
        )

    def history(self, user_id, assistant_type, session_id):
        msgs = self._sessions.get((user_id, assistant_type), {}).get(session_id, [])
        return [{"role": m["role"], "content": m["content"]} for m in msgs]

    def list_sessions(self, user_id, assistant_type):
        result = []
        for sid, msgs in self._sessions.get((user_id, assistant_type), {}).items():
            if not msgs:
                continue
            first_user = next((m for m in msgs if m["role"] == "user"), None)
            result.append({
                "session_id": sid,
                "title": (first_user["content"] if first_user else "")[:30],
                "message_count": len(msgs),
                "updated_at": msgs[-1]["ts"],
            })
        result.sort(key=lambda s: s["updated_at"], reverse=True)
        return result

    def delete_session(self, user_id, assistant_type, session_id):
        self._sessions.get((user_id, assistant_type), {}).pop(session_id, None)


_TABLE_SQL = """
CREATE TABLE IF NOT EXISTS agent_session (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_id VARCHAR(64) NOT NULL,
    assistant_type VARCHAR(16) NOT NULL DEFAULT 'buyer',
    role VARCHAR(16) NOT NULL,
    content MEDIUMTEXT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user_type_session (user_id, assistant_type, session_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
"""


class DatabaseSessionStore(SessionStore):
    """MySQL 存储（表 agent_session），懒连接、每操作独立连接（线程安全）。"""

    def __init__(self, host: str, port: int, user: str, password: str, database: str):
        self._host = host
        self._port = port
        self._user = user
        self._password = password
        self._database = database
        self._table_ready = False

    def _connect(self):
        return pymysql.connect(
            host=self._host,
            port=self._port,
            user=self._user,
            password=self._password,
            database=self._database,
            charset="utf8mb4",
            autocommit=True,
            cursorclass=pymysql.cursors.DictCursor,
        )

    @staticmethod
    def _uid(user_id: str) -> int:
        try:
            return int(user_id)
        except (TypeError, ValueError):
            return 0

    def _ensure_table(self):
        if self._table_ready:
            return
        with self._connect() as conn:
            with conn.cursor() as cur:
                cur.execute(_TABLE_SQL)
                # 旧表迁移：已存在但缺 assistant_type 列时补列（不清数据）
                cur.execute(
                    "SELECT COUNT(*) FROM information_schema.columns "
                    "WHERE table_schema=%s AND table_name='agent_session' AND column_name='assistant_type'",
                    (self._database,),
                )
                if cur.fetchone()["COUNT(*)"] == 0:
                    cur.execute(
                        "ALTER TABLE agent_session "
                        "ADD COLUMN assistant_type VARCHAR(16) NOT NULL DEFAULT 'buyer'"
                    )
        self._table_ready = True

    def create(self, user_id, assistant_type):
        return uuid.uuid4().hex

    def append(self, user_id, assistant_type, session_id, role, content):
        self._ensure_table()
        with self._connect() as conn:
            with conn.cursor() as cur:
                cur.execute(
                    "INSERT INTO agent_session (user_id, session_id, assistant_type, role, content) "
                    "VALUES (%s, %s, %s, %s, %s)",
                    (self._uid(user_id), session_id, assistant_type, role, content),
                )

    def history(self, user_id, assistant_type, session_id):
        self._ensure_table()
        with self._connect() as conn:
            with conn.cursor() as cur:
                cur.execute(
                    "SELECT role, content FROM agent_session "
                    "WHERE user_id=%s AND assistant_type=%s AND session_id=%s ORDER BY id ASC",
                    (self._uid(user_id), assistant_type, session_id),
                )
                return [{"role": r["role"], "content": r["content"]} for r in cur.fetchall()]

    def list_sessions(self, user_id, assistant_type):
        self._ensure_table()
        with self._connect() as conn:
            with conn.cursor() as cur:
                cur.execute(
                    "SELECT s.session_id, "
                    "       (SELECT t.content FROM agent_session t "
                    "         WHERE t.user_id=s.user_id AND t.assistant_type=s.assistant_type "
                    "           AND t.session_id=s.session_id AND t.role='user' "
                    "         ORDER BY t.id ASC LIMIT 1) AS first_user_content, "
                    "       COUNT(*) AS message_count, "
                    "       MAX(s.created_at) AS updated_at "
                    "FROM agent_session s "
                    "WHERE s.user_id=%s AND s.assistant_type=%s "
                    "GROUP BY s.session_id "
                    "ORDER BY updated_at DESC",
                    (self._uid(user_id), assistant_type),
                )
                return [
                    {
                        "session_id": r["session_id"],
                        "title": (r["first_user_content"] or "")[:30],
                        "message_count": r["message_count"],
                        "updated_at": r["updated_at"],
                    }
                    for r in cur.fetchall()
                ]

    def delete_session(self, user_id, assistant_type, session_id):
        self._ensure_table()
        with self._connect() as conn:
            with conn.cursor() as cur:
                cur.execute(
                    "DELETE FROM agent_session "
                    "WHERE user_id=%s AND assistant_type=%s AND session_id=%s",
                    (self._uid(user_id), assistant_type, session_id),
                )


def create_store() -> SessionStore:
    s = load_settings()
    return DatabaseSessionStore(s.db_host, s.db_port, s.db_user, s.db_password, s.db_name)


store = create_store()
