import os
from dataclasses import dataclass


@dataclass(frozen=True)
class Settings:
    java_base_url: str
    model: str
    anthropic_api_key: str | None


def load_settings() -> Settings:
    return Settings(
        java_base_url=os.environ.get("JAVA_BASE_URL", "http://localhost:8080"),
        model="claude-opus-5-5",
        anthropic_api_key=os.environ.get("ANTHROPIC_API_KEY"),
    )
