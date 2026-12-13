import json

from openai import OpenAI

from app.config import load_settings
from app.tools import BUYER_TOOL_HANDLERS, BUYER_TOOL_SCHEMAS, dispatch_tool

BUYER_SYSTEM_PROMPT = (
    "你是本商城的购物助手，只服务当前登录买家本人，永远只读/操作「本人」数据。"
    "涉及取消订单、确认收货、加购、下单等写操作，必须先向用户说明并征得确认，不得擅自执行。"
    "金额、库存、时间以工具返回为准，不编造。"
)


def run_buyer_agent(messages: list[dict], model: str | None = None) -> str:
    settings = load_settings()
    model = model or settings.model
    client = OpenAI(api_key=settings.deepseek_api_key, base_url=settings.deepseek_base_url)

    full = [{"role": "system", "content": BUYER_SYSTEM_PROMPT}, *messages]

    while True:
        resp = client.chat.completions.create(
            model=model,
            messages=full,
            tools=BUYER_TOOL_SCHEMAS,
        )
        msg = resp.choices[0].message
        if msg.tool_calls:
            full.append(msg)
            for tc in msg.tool_calls:
                args = json.loads(tc.function.arguments or "{}")
                try:
                    result = dispatch_tool(BUYER_TOOL_HANDLERS, tc.function.name, args)
                except Exception as exc:  # noqa: BLE001
                    result = {"error": str(exc)}
                full.append({
                    "role": "tool",
                    "tool_call_id": tc.id,
                    "content": json.dumps(result, ensure_ascii=False, default=str),
                })
        else:
            return msg.content or ""
