from anthropic import Anthropic

from app.tools import BUYER_TOOLS

BUYER_SYSTEM_PROMPT = (
    "你是本商城的购物助手，只服务当前登录买家本人，永远只读/操作「本人」数据。"
    "涉及取消订单、确认收货、加购、下单等写操作，必须先向用户说明并征得确认，不得擅自执行。"
    "金额、库存、时间以工具返回为准，不编造。"
)


def run_buyer_agent(messages: list[dict], model: str = "claude-opus-5-5") -> str:
    client = Anthropic()
    runner = client.beta.messages.tool_runner(
        model=model,
        max_tokens=16000,
        tools=BUYER_TOOLS,
        system=BUYER_SYSTEM_PROMPT,
        messages=messages,
    )
    final = runner.until_done()
    text_blocks = [b for b in final.content if b.type == "text"]
    return "\n".join(b.text for b in text_blocks)
