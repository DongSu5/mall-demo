from app.config import load_settings


def test_load_settings_defaults():
    s = load_settings()
    assert s.java_base_url == "http://localhost:8080"
    assert s.model == "claude-opus-5-5"
    assert s.anthropic_api_key is None


def test_load_settings_from_env(monkeypatch):
    monkeypatch.setenv("JAVA_BASE_URL", "http://x:9999")
    monkeypatch.setenv("ANTHROPIC_API_KEY", "sk-test")
    s = load_settings()
    assert s.java_base_url == "http://x:9999"
    assert s.anthropic_api_key == "sk-test"
