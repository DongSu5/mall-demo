from app.backend import unwrap
from app.tools.catalog import _list_categories


def _list_my_products(client, keyword=None, status=None, page=1, size=10):
    params = {"keyword": keyword, "status": status, "current": page, "size": size}
    params = {k: v for k, v in params.items() if v is not None}
    return unwrap(client.get("/api/merchant/products", params=params))


def _get_product_detail(client, product_id):
    return unwrap(client.get(f"/api/merchant/products/{product_id}"))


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
]


HANDLERS = {
    "list_categories": _list_categories,
    "list_my_products": _list_my_products,
    "get_product_detail": _get_product_detail,
}
