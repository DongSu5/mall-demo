"""买家购物车工具：查看购物车（按店铺分组）。"""
from app.backend import unwrap


def _get_cart(client):
    return unwrap(client.get("/api/cart"))


TOOL_SCHEMAS = [
    {
        "type": "function",
        "function": {
            "name": "get_cart",
            "description": "买家想查看自己的购物车（按店铺分组）时调用。",
            "parameters": {"type": "object", "properties": {}},
        },
    },
]


HANDLERS = {
    "get_cart": _get_cart,
}
