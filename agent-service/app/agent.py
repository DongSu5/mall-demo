import json

from openai import OpenAI

from app.config import load_settings
from app.tools import (
    BUYER_TOOL_HANDLERS,
    BUYER_TOOL_SCHEMAS,
    MERCHANT_TOOL_HANDLERS,
    MERCHANT_TOOL_SCHEMAS,
    dispatch_tool,
)

BUYER_SYSTEM_PROMPT = (
    "你是本商城的购物助手，只服务当前登录买家本人，永远只读/操作「本人」数据。"
    "涉及取消订单、确认收货、加购、下单等写操作，必须先向用户说明并征得确认，不得擅自执行。"
    "金额、库存、时间以工具返回为准，不编造。"
)

MERCHANT_SYSTEM_PROMPT = (
    "你是本商城的卖家助手，只服务当前登录卖家的本店，只能读/写本店商品与订单（越权会被后端拒绝）。"
    "上架、编辑、删除、上下架、发货等写操作，必须先向用户展示草稿/清单并征得确认，"
    "用户明确同意后才可调用对应写工具，不得擅自执行。"
    "经营统计只做只读，不执行任何变更。金额、库存、时间以工具返回为准，不编造。"
)


def _run_agent(system_prompt: str, tools: list, handlers: dict, messages: list, model: str) -> str:
    settings = load_settings()
    client = OpenAI(api_key=settings.deepseek_api_key, base_url=settings.deepseek_base_url)

    full = [{"role": "system", "content": system_prompt}, *messages]

    while True:
        resp = client.chat.completions.create(
            model=model,
            messages=full,
            tools=tools,
        )
        msg = resp.choices[0].message
        if msg.tool_calls:
            full.append(msg)
            for tc in msg.tool_calls:
                args = json.loads(tc.function.arguments or "{}")
                try:
                    result = dispatch_tool(handlers, tc.function.name, args)
                except Exception as exc:  # noqa: BLE001
                    result = {"error": str(exc)}
                full.append({
                    "role": "tool",
                    "tool_call_id": tc.id,
                    "content": json.dumps(result, ensure_ascii=False, default=str),
                })
        else:
            return msg.content or ""


def run_buyer_agent(messages: list, model: str | None = None) -> str:
    settings = load_settings()
    model = model or settings.model
    return _run_agent(BUYER_SYSTEM_PROMPT, BUYER_TOOL_SCHEMAS, BUYER_TOOL_HANDLERS, messages, model)


def run_merchant_agent(messages: list, model: str | None = None) -> str:
    settings = load_settings()
    model = model or settings.model
    return _run_agent(MERCHANT_SYSTEM_PROMPT, MERCHANT_TOOL_SCHEMAS, MERCHANT_TOOL_HANDLERS, messages, model)
