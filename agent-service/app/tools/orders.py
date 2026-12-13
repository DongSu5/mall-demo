"""买家订单工具：订单列表、订单详情。"""
from app.backend import unwrap


def _list_orders(client, status=None, page=1, size=10):
    params = {"status": status, "current": page, "size": size}
    params = {k: v for k, v in params.items() if v is not None}
    return unwrap(client.get("/api/orders", params=params))


def _get_order_detail(client, order_id):
    return unwrap(client.get(f"/api/orders/{order_id}"))


TOOL_SCHEMAS = [
    {
        "type": "function",
        "function": {
            "name": "list_orders",
            "description": "买家想查看自己的订单列表时调用。",
            "parameters": {
                "type": "object",
                "properties": {
                    "status": {"type": "string", "enum": ["PENDING_PAYMENT", "PENDING_SHIPMENT", "PENDING_RECEIPT", "COMPLETED", "CANCELLED"], "description": "订单状态，可选，省略则查全部"},
                    "page": {"type": "integer", "description": "页码，从1开始"},
                    "size": {"type": "integer", "description": "每页数量"},
                },
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "get_order_detail",
            "description": "买家想查看某笔订单的详情与状态时间线时调用。",
            "parameters": {
                "type": "object",
                "properties": {"order_id": {"type": "integer", "description": "订单ID（数字）"}},
                "required": ["order_id"],
            },
        },
    },
]


HANDLERS = {
    "list_orders": _list_orders,
    "get_order_detail": _get_order_detail,
}
