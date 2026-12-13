"""买家商品工具：搜索商品、商品详情、分类树。"""
from app.backend import get_client, unwrap


def _search_products(client, keyword, category_id=None, min_price=None, max_price=None,
                     sort="latest", page=1, size=12):
    params = {
        "keyword": keyword,
        "categoryId": category_id,
        "minPrice": min_price,
        "maxPrice": max_price,
        "sort": sort,
        "current": page,
        "size": size,
    }
    params = {k: v for k, v in params.items() if v is not None}
    return unwrap(client.get("/api/products", params=params))


def _get_product_detail(client, product_id):
    return unwrap(client.get(f"/api/products/{product_id}"))


def _list_categories(client):
    return unwrap(client.get("/api/categories"))


TOOL_SCHEMAS = [
    {
        "type": "function",
        "function": {
            "name": "search_products",
            "description": "买家想按关键词、分类、价格区间或排序查找商品时调用。",
            "parameters": {
                "type": "object",
                "properties": {
                    "keyword": {"type": "string", "description": "搜索关键词"},
                    "category_id": {"type": "integer", "description": "商品分类ID，可选"},
                    "min_price": {"type": "number", "description": "最低价格，可选"},
                    "max_price": {"type": "number", "description": "最高价格，可选"},
                    "sort": {"type": "string", "enum": ["latest", "sales", "price_asc", "price_desc"], "description": "排序方式"},
                    "page": {"type": "integer", "description": "页码，从1开始"},
                    "size": {"type": "integer", "description": "每页数量"},
                },
                "required": ["keyword"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "get_product_detail",
            "description": "买家想看某个商品的详情、SKU规格与库存时调用。",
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
            "name": "list_categories",
            "description": "买家想了解启用的商品分类（两级分类树）时调用。",
            "parameters": {"type": "object", "properties": {}},
        },
    },
]


HANDLERS = {
    "search_products": _search_products,
    "get_product_detail": _get_product_detail,
    "list_categories": _list_categories,
}
