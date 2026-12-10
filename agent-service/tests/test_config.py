from app.config import load_settings


def test_load_settings_defaults(monkeypatch):
    monkeypatch.delenv("DEEPSEEK_API_KEY", raising=False)
    monkeypatch.delenv("DEEPSEEK_BASE_URL", raising=False)
    monkeypatch.delenv("DEEPSEEK_MODEL", raising=False)
    s = load_settings()
    assert s.java_base_url == "http://localhost:8080"
    assert s.model == "deepseek-flash"
    assert s.deepseek_api_key is None
    assert s.deepseek_base_url == "https://api.deepseek.com"


def test_load_settings_from_env(monkeypatch):
    monkeypatch.setenv("JAVA_BASE_URL", "http://x:9999")
    monkeypatch.setenv("DEEPSEEK_API_KEY", "sk-test")
    monkeypatch.setenv("DEEPSEEK_MODEL", "deepseek-test")
    s = load_settings()
    assert s.java_base_url == "http://x:9999"
    assert s.deepseek_api_key == "sk-test"
    assert s.model == "deepseek-test"
