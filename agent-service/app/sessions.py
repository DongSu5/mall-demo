import json
import os
import uuid
from pathlib import Path


class SessionStore:
    """会话按 userId 隔离存储，落到本地 JSON 文件，服务重启后不丢失。"""

    def __init__(self, path: str | None = None):
        default = Path(__file__).resolve().parent.parent / "data" / "sessions.json"
        self._path = Path(path) if path else Path(os.environ.get("SESSION_FILE", str(default)))
        self._sessions: dict[str, dict[str, list[dict]]] = self._load()

    def _load(self) -> dict:
        if self._path.exists():
            try:
                data = json.loads(self._path.read_text(encoding="utf-8"))
                if isinstance(data, dict):
                    return data
            except Exception:
                pass
        return {}

    def _save(self) -> None:
        self._path.parent.mkdir(parents=True, exist_ok=True)
        self._path.write_text(json.dumps(self._sessions, ensure_ascii=False), encoding="utf-8")

    def create(self, user_id: str) -> str:
        sid = uuid.uuid4().hex
        self._sessions.setdefault(user_id, {})[sid] = []
        self._save()
        return sid

    def append(self, user_id: str, session_id: str, role: str, content: str) -> None:
        self._sessions.setdefault(user_id, {}).setdefault(session_id, []).append(
            {"role": role, "content": content}
        )
        self._save()

    def history(self, user_id: str, session_id: str) -> list[dict]:
        return list(self._sessions.get(user_id, {}).get(session_id, []))


store = SessionStore()
