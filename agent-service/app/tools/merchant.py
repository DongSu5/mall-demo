"""卖家工具：本店商品/订单只读 + 经营统计 + 商品草稿 + 写操作。

写操作（publish/edit/delete/set_status/ship）只做「执行」不做「确认」——
确认由 system prompt 约束模型在调用前征得用户同意，实现 human-in-the-loop。
"""
from app.backend import BackendError, unwrap
from app.llm import generate_product_draft
from app.tools.catalog import _list_categories


def _list_my_products(client, keyword=None, status=None, page=1, size=10):
    params = {"keyword": keyword, "status": status, "current": page, "size": size}
    params = {k: v for k, v in params.items() if v is not None}
    return unwrap(client.get("/api/merchant/products", params=params))


def _get_product_detail(client, product_id):
    return unwrap(client.get(f"/api/merchant/products/{product_id}"))


def _list_orders(client, status=None, page=1, size=10):
    params = {"status": status, "current": page, "size": size}
    params = {k: v for k, v in params.items() if v is not None}
    return unwrap(client.get("/api/merchant/orders", params=params))


def _iter_all_orders(client, status=None):
    size = 50
    current = 1
    orders = []
    while True:
        params = {"status": status, "current": current, "size": size}
        params = {k: v for k, v in params.items() if v is not None}
        data = unwrap(client.get("/api/merchant/orders", params=params))
        records = data.get("records", [])
        orders.extend(records)
        if not records or len(orders) >= data.get("total", 0):
            break
        current += 1
    return orders


def _get_order_detail(client, order_id):
    for order in _iter_all_orders(client):
        if order.get("id") == order_id:
            return order
    raise BackendError("订单不存在")


def _get_store_stats(client):
    def _count(path, status=None):
        params = {"status": status, "current": 1, "size": 1}
        params = {k: v for k, v in params.items() if v is not None}
        return unwrap(client.get(path, params=params)).get("total", 0)

    return {
        "product_total": _count("/api/merchant/products"),
        "on_sale": _count("/api/merchant/products", "ON_SALE"),
        "pending_shipment": _count("/api/merchant/orders", "PENDING_SHIPMENT"),
        "completed": _count("/api/merchant/orders", "COMPLETED"),
    }


def _sales_query(client, group_by, status=None):
    orders = _iter_all_orders(client, status)
    if group_by == "product":
        agg = {}
        for order in orders:
            for item in order.get("items", []):
                name = item.get("productName")
                if not name:
                    continue
                slot = agg.setdefault(name, {"quantity": 0, "subtotal": 0.0})
                slot["quantity"] += item.get("quantity", 0) or 0
                slot["subtotal"] += float(item.get("subtotal", 0) or 0)
        items = [
            {"product_name": n, "quantity": s["quantity"], "subtotal": s["subtotal"]}
            for n, s in agg.items()
        ]
        items.sort(key=lambda x: x["quantity"], reverse=True)
        return {"items": items}
    if group_by == "day":
        agg = {}
        for order in orders:
            date = (order.get("createdAt") or "")[:10]
            if not date:
                continue
            slot = agg.setdefault(date, {"orders": 0, "subtotal": 0.0})
            slot["orders"] += 1
            slot["subtotal"] += float(order.get("totalAmount", 0) or 0)
        items = [
            {"date": d, "orders": s["orders"], "subtotal": s["subtotal"]}
            for d, s in agg.items()
        ]
        items.sort(key=lambda x: x["date"])
        return {"items": items}
    raise ValueError(f"不支持的聚合维度: {group_by}")


def _create_product_draft(client, description, category_id, category_name=None):
    return generate_product_draft(description, category_id, category_name).model_dump()


def _product_body(category_id, name, price, stock, subtitle=None, detail=None,
                  main_image=None, specs=None, status="DRAFT"):
    body = {
        "categoryId": category_id,
        "name": name,
        "status": status,
        "skus": [{"specs": specs or "{}", "price": price, "stock": stock}],
    }
    if subtitle is not None:
        body["subtitle"] = subtitle
    if detail is not None:
        body["detail"] = detail
    if main_image is not None:
        body["mainImage"] = main_image
    return body


def _publish_product(client, category_id, name, price, stock, subtitle=None,
                     detail=None, main_image=None, specs=None, status="DRAFT"):
    body = _product_body(category_id, name, price, stock, subtitle, detail, main_image, specs, status)
    return unwrap(client.post("/api/merchant/products", json=body))


def _edit_product(client, product_id, category_id, name, price, stock, subtitle=None,
                  detail=None, main_image=None, specs=None, status="DRAFT"):
    body = _product_body(category_id, name, price, stock, subtitle, detail, main_image, specs, status)
    return unwrap(client.put(f"/api/merchant/products/{product_id}", json=body))


def _delete_product(client, product_id):
    return unwrap(client.delete(f"/api/merchant/products/{product_id}"))


def _set_product_status(client, product_id, status):
    return unwrap(client.put(f"/api/merchant/products/{product_id}/status", json={"status": status}))


def _ship_order(client, order_id):
    return unwrap(client.post(f"/api/merchant/orders/{order_id}/ship"))


TOOL_SCHEMAS = [
    {
        "type": "function",
        "function": {
            "name": "list_categories",
            "description": "卖家想了解启用的商品分类（两级分类树）以便上架选分类时调用。",
            "parameters": {"type": "object", "properties": {}},
        },
    },
    {
        "type": "function",
        "function": {
            "name": "list_my_products",
            "description": "卖家想查看本店商品列表时调用。",
            "parameters": {
                "type": "object",
                "properties": {
                    "keyword": {"type": "string", "description": "商品名称关键词，可选"},
                    "status": {"type": "string", "enum": ["DRAFT", "ON_SALE", "OFF_SALE"], "description": "商品状态，可选"},
                    "page": {"type": "integer", "description": "页码，从1开始"},
                    "size": {"type": "integer", "description": "每页数量"},
                },
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "get_product_detail",
            "description": "卖家想查看本店某个商品的详情（编辑用）时调用。",
            "parameters": {
                "type": "object",
                "properties": {"product_id": {"type": "integer", "description": "商品ID"}},
                "required": ["product_id"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "list_orders",
            "description": "卖家想查看本店订单列表时调用。",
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
            "description": "卖家想查看本店某笔订单的详情与状态时调用。",
            "parameters": {
                "type": "object",
                "properties": {"order_id": {"type": "integer", "description": "订单ID（数字）"}},
                "required": ["order_id"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "get_store_stats",
            "description": "卖家想查看本店经营概览（商品总数、在售、待发货、已完成）时调用。",
            "parameters": {"type": "object", "properties": {}},
        },
    },
    {
        "type": "function",
        "function": {
            "name": "sales_query",
            "description": "卖家想按商品或按天聚合本店销售统计（只读）时调用。",
            "parameters": {
                "type": "object",
                "properties": {
                    "group_by": {"type": "string", "enum": ["product", "day"], "description": "聚合维度：product 按商品，day 按天"},
                    "status": {"type": "string", "enum": ["PENDING_PAYMENT", "PENDING_SHIPMENT", "PENDING_RECEIPT", "COMPLETED", "CANCELLED"], "description": "订单状态过滤，可选"},
                },
                "required": ["group_by"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "create_product_draft",
            "description": "卖家想根据描述生成商品上架草稿（标题/卖点/价格/库存/SKU，不落库）时调用。",
            "parameters": {
                "type": "object",
                "properties": {
                    "description": {"type": "string", "description": "商品描述"},
                    "category_id": {"type": "integer", "description": "商品分类ID"},
                    "category_name": {"type": "string", "description": "分类名称，可选"},
                },
                "required": ["description", "category_id"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "publish_product",
            "description": "卖家确认草稿后真正上架商品（写操作，须用户确认后调用）。",
            "parameters": {
                "type": "object",
                "properties": {
                    "category_id": {"type": "integer", "description": "商品分类ID"},
                    "name": {"type": "string", "description": "商品名称"},
                    "price": {"type": "number", "description": "售价"},
                    "stock": {"type": "integer", "description": "库存"},
                    "subtitle": {"type": "string", "description": "副标题，可选"},
                    "detail": {"type": "string", "description": "详情，可选"},
                    "main_image": {"type": "string", "description": "主图URL，可选"},
                    "specs": {"type": "string", "description": '规格JSON字符串，无规格用 "{}"'},
                    "status": {"type": "string", "enum": ["DRAFT", "ON_SALE", "OFF_SALE"], "description": "商品状态，默认 DRAFT"},
                },
                "required": ["category_id", "name", "price", "stock"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "edit_product",
            "description": "卖家确认后编辑本店商品（写操作，SKU 整体替换，须用户确认后调用）。",
            "parameters": {
                "type": "object",
                "properties": {
                    "product_id": {"type": "integer", "description": "商品ID"},
                    "category_id": {"type": "integer", "description": "商品分类ID"},
                    "name": {"type": "string", "description": "商品名称"},
                    "price": {"type": "number", "description": "售价"},
                    "stock": {"type": "integer", "description": "库存"},
                    "subtitle": {"type": "string", "description": "副标题，可选"},
                    "detail": {"type": "string", "description": "详情，可选"},
                    "main_image": {"type": "string", "description": "主图URL，可选"},
                    "specs": {"type": "string", "description": '规格JSON字符串，无规格用 "{}"'},
                    "status": {"type": "string", "enum": ["DRAFT", "ON_SALE", "OFF_SALE"], "description": "商品状态，默认 DRAFT"},
                },
                "required": ["product_id", "category_id", "name", "price", "stock"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "delete_product",
            "description": "卖家确认后删除本店商品（写操作，须用户确认后调用）。",
            "parameters": {
                "type": "object",
                "properties": {"product_id": {"type": "integer", "description": "商品ID"}},
                "required": ["product_id"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "set_product_status",
            "description": "卖家确认后上架/下架本店商品（写操作，须用户确认后调用）。",
            "parameters": {
                "type": "object",
                "properties": {
                    "product_id": {"type": "integer", "description": "商品ID"},
                    "status": {"type": "string", "enum": ["DRAFT", "ON_SALE", "OFF_SALE"], "description": "目标状态"},
                },
                "required": ["product_id", "status"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "ship_order",
            "description": "卖家确认后发货（写操作，推进订单状态机，须用户确认后调用）。",
            "parameters": {
                "type": "object",
                "properties": {"order_id": {"type": "integer", "description": "订单ID（数字）"}},
                "required": ["order_id"],
            },
        },
    },
]


HANDLERS = {
    "list_categories": _list_categories,
    "list_my_products": _list_my_products,
    "get_product_detail": _get_product_detail,
    "list_orders": _list_orders,
    "get_order_detail": _get_order_detail,
    "get_store_stats": _get_store_stats,
    "sales_query": _sales_query,
    "create_product_draft": _create_product_draft,
    "publish_product": _publish_product,
    "edit_product": _edit_product,
    "delete_product": _delete_product,
    "set_product_status": _set_product_status,
    "ship_order": _ship_order,
}
