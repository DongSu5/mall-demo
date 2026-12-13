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
    db_host: str
    db_port: int
    db_user: str
    db_password: str
    db_name: str


def load_settings() -> Settings:
    return Settings(
        java_base_url=os.environ.get("JAVA_BASE_URL", "http://localhost:8080"),
        model=os.environ.get("DEEPSEEK_MODEL", "deepseek-flash"),
        deepseek_api_key=os.environ.get("DEEPSEEK_API_KEY"),
        deepseek_base_url=os.environ.get("DEEPSEEK_BASE_URL", "https://api.deepseek.com"),
        db_host=os.environ.get("DB_HOST", "localhost"),
        db_port=int(os.environ.get("DB_PORT", "3306")),
        db_user=os.environ.get("DB_USERNAME", "mall_user"),
        db_password=os.environ.get("DB_PASSWORD", "mall_pass_2024"),
        db_name=os.environ.get("DB_NAME", "mall"),
    )
