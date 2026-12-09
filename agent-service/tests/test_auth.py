import pytest

from app.auth import current_token, get_token, set_token


@pytest.fixture(autouse=True)
def _reset_token():
    yield
    current_token.set(None)


def test_token_roundtrip():
    set_token("abc")
    assert get_token() == "abc"


def test_token_default_none():
    assert get_token() is None
