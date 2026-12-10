import os
from dataclasses import dataclass
from pathlib import Path

from dotenv import load_dotenv

load_dotenv(Path(__file__).resolve().parent.parent / ".env")


@dataclass(frozen=True)
class Settings:
    java_base_url: str
    model: str
    deepseek_api_key: str | None
    deepseek_base_url: str


def load_settings() -> Settings:
    return Settings(
        java_base_url=os.environ.get("JAVA_BASE_URL", "http://localhost:8080"),
        model=os.environ.get("DEEPSEEK_MODEL", "deepseek-flash"),
        deepseek_api_key=os.environ.get("DEEPSEEK_API_KEY"),
        deepseek_base_url=os.environ.get("DEEPSEEK_BASE_URL", "https://api.deepseek.com"),
    )
