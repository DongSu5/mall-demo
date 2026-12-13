"""商品草稿生成：卖家说一句「帮我上架 xxx」，由大模型生成结构化商品草稿。

与主循环独立：这里是单独一次 DeepSeek 调用，要求输出 JSON，
再用 Pydantic 解析成 ProductDraft，不落库（真正上架走 publish_product 工具）。
"""
from openai import OpenAI
from pydantic import BaseModel

from app.config import load_settings


class ProductDraft(BaseModel):
    name: str
    subtitle: str = ""
    detail: str = ""
    price: float
    stock: int
    specs: str = "{}"


def build_draft_prompt(description: str, category_id: int, category_name: str | None = None) -> str:
    category = category_name or f"分类ID {category_id}"
    return (
        "你是电商商品文案助手。根据下面的商品描述生成一份商品草稿，只输出一个 JSON 对象，不要任何解释。\n"
        "JSON 字段：name(名称，≤200字)、subtitle(副标题)、detail(详情)、"
        'price(售价，数字，>0)、stock(库存，整数，≥0)、specs(规格 JSON 字符串，无规格用 "{}")。\n'
        f"分类：{category}（ID {category_id}）\n"
        f"商品描述：{description}\n"
        "请只输出 JSON。"
    )


def parse_draft(text: str) -> ProductDraft:
    try:
        return ProductDraft.model_validate_json(text)
    except Exception:
        raise ValueError("草稿解析失败")


def generate_product_draft(description: str, category_id: int, category_name: str | None = None) -> ProductDraft:
    settings = load_settings()
    client = OpenAI(api_key=settings.deepseek_api_key, base_url=settings.deepseek_base_url)
    resp = client.chat.completions.create(
        model=settings.model,
        messages=[{"role": "user", "content": build_draft_prompt(description, category_id, category_name)}],
    )
    text = resp.choices[0].message.content or ""
    return parse_draft(text)
