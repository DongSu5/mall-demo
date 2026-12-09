import contextvars

current_token: contextvars.ContextVar[str | None] = contextvars.ContextVar(
    "current_token", default=None
)


def set_token(token: str | None) -> None:
    current_token.set(token)


def get_token() -> str | None:
    return current_token.get()
