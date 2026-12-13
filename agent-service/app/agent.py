"""Agent 主循环：定义买家、卖家两个 Agent 的 system prompt 与运行逻辑。

核心是 _run_agent：把对话交给大模型（DeepSeek，走 OpenAI 兼容协议）。
模型每轮会决定「直接回答」还是「调用某个工具」：
  - 直接回答 → 返回文本，结束；
  - 调用工具 → 执行工具、把结果回填进对话，再让模型继续，直到给出最终文本。
因此一次请求里工具可能被调用多轮（例如先查分类、再搜商品、再查详情）。
"""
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

# system prompt 是 Agent 的「人设」与行为约束：
# 只操作本人/本店数据、写操作必须先确认、数据以工具返回为准不编造。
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

    # system 放最前，随后是历史对话
    full = [{"role": "system", "content": system_prompt}, *messages]

    while True:  # 工具调用循环：一轮请求可能多次调用工具
        resp = client.chat.completions.create(
            model=model,
            messages=full,
            tools=tools,  # 告诉模型「你能调这些工具」
        )
        msg = resp.choices[0].message
        if msg.tool_calls:
            # 模型决定调用工具：把它的调用消息加入对话，再逐条执行
            full.append(msg)
            for tc in msg.tool_calls:
                args = json.loads(tc.function.arguments or "{}")
                try:
                    result = dispatch_tool(handlers, tc.function.name, args)
                except Exception as exc:  # noqa: BLE001
                    # 工具出错也作为结果回给模型，让它自行解释/重试
                    result = {"error": str(exc)}
                full.append({
                    "role": "tool",
                    "tool_call_id": tc.id,
                    "content": json.dumps(result, ensure_ascii=False, default=str),
                })
        else:
            # 模型给出最终文本回复
            return msg.content or ""


def run_buyer_agent(messages: list, model: str | None = None) -> str:
    settings = load_settings()
    model = model or settings.model
    return _run_agent(BUYER_SYSTEM_PROMPT, BUYER_TOOL_SCHEMAS, BUYER_TOOL_HANDLERS, messages, model)


def run_merchant_agent(messages: list, model: str | None = None) -> str:
    settings = load_settings()
    model = model or settings.model
    return _run_agent(MERCHANT_SYSTEM_PROMPT, MERCHANT_TOOL_SCHEMAS, MERCHANT_TOOL_HANDLERS, messages, model)
