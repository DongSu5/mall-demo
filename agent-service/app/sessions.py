import uuid


class SessionStore:
    def __init__(self):
        self._sessions: dict[str, list[dict]] = {}

    def create(self) -> str:
        sid = uuid.uuid4().hex
        self._sessions[sid] = []
        return sid

    def append(self, session_id: str, role: str, content: str) -> None:
        self._sessions.setdefault(session_id, []).append(
            {"role": role, "content": content}
        )

    def history(self, session_id: str) -> list[dict]:
        return list(self._sessions.get(session_id, []))


store = SessionStore()
