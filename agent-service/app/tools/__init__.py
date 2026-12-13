"""工具注册中心：把各模块的工具汇总成 buyer / merchant 两套。

两个概念：
  - TOOL_SCHEMAS：工具的描述（名字 + 参数 JSON schema），给大模型看，
    让模型知道「有哪些工具、各自需要什么参数」。
  - TOOL_HANDLERS：名字 → 处理函数的映射，实际执行工具调用。
  - dispatch_tool：按名字分发，并自动注入后端 HTTP 客户端(get_client())。
"""
from app.backend import get_client
from app.tools.cart import HANDLERS as _cart_handlers, TOOL_SCHEMAS as _cart_schemas
from app.tools.catalog import HANDLERS as _catalog_handlers, TOOL_SCHEMAS as _catalog_schemas
from app.tools.merchant import HANDLERS as _merchant_handlers, TOOL_SCHEMAS as _merchant_schemas
from app.tools.orders import HANDLERS as _orders_handlers, TOOL_SCHEMAS as _orders_schemas

# 买家工具：商品搜索/详情/分类 + 订单 + 购物车（只读为主）
BUYER_TOOL_SCHEMAS = _catalog_schemas + _orders_schemas + _cart_schemas
BUYER_TOOL_HANDLERS = {**_catalog_handlers, **_orders_handlers, **_cart_handlers}

# 卖家工具：商品/订单/统计/上架草稿/写操作（全部在 merchant.py）
MERCHANT_TOOL_SCHEMAS = _merchant_schemas
MERCHANT_TOOL_HANDLERS = _merchant_handlers


def dispatch_tool(handlers: dict, name: str, args: dict) -> dict:
    """按工具名找到处理函数并执行；handlers 决定是买家还是卖家工具集。"""
    handler = handlers[name]
    return handler(get_client(), **args)
