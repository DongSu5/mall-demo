import base64
import json

import pytest

from app.auth import current_token, extract_user_id, get_token, set_token


@pytest.fixture(autouse=True)
def _reset_token():
    yield
    current_token.set(None)


def test_token_roundtrip():
    set_token("abc")
    assert get_token() == "abc"


def test_token_default_none():
    assert get_token() is None


def _make_token(sub: str) -> str:
    payload = json.dumps({"sub": sub, "username": "x"})
    b64 = base64.urlsafe_b64encode(payload.encode()).decode().rstrip("=")
    return f"h.{b64}.sig"


def test_extract_user_id():
    assert extract_user_id(_make_token("42")) == "42"


def test_extract_user_id_invalid():
    assert extract_user_id("not-a-jwt") == ""
    assert extract_user_id(None) == ""
