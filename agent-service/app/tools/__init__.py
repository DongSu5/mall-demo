from app.backend import get_client
from app.tools.cart import HANDLERS as _cart_handlers, TOOL_SCHEMAS as _cart_schemas
from app.tools.catalog import HANDLERS as _catalog_handlers, TOOL_SCHEMAS as _catalog_schemas
from app.tools.merchant import HANDLERS as _merchant_handlers, TOOL_SCHEMAS as _merchant_schemas
from app.tools.orders import HANDLERS as _orders_handlers, TOOL_SCHEMAS as _orders_schemas

BUYER_TOOL_SCHEMAS = _catalog_schemas + _orders_schemas + _cart_schemas
BUYER_TOOL_HANDLERS = {**_catalog_handlers, **_orders_handlers, **_cart_handlers}

MERCHANT_TOOL_SCHEMAS = _merchant_schemas
MERCHANT_TOOL_HANDLERS = _merchant_handlers


def dispatch_tool(handlers: dict, name: str, args: dict) -> dict:
    handler = handlers[name]
    return handler(get_client(), **args)
