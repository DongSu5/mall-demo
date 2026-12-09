from anthropic import beta_tool

from app.backend import BackendClient, get_client, unwrap


def _search_products(client: BackendClient, keyword: str, category_id, min_price, max_price,
                     sort: str, page: int, size: int) -> dict:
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


@beta_tool
def search_products(keyword: str, category_id: int | None = None,
                    min_price: float | None = None, max_price: float | None = None,
                    sort: str = "latest", page: int = 1, size: int = 12) -> dict:
    """买家想按关键词、分类、价格区间或排序查找商品时调用。

    Args:
        keyword: 搜索关键词。
        category_id: 商品分类ID，可选。
        min_price: 最低价格，可选。
        max_price: 最高价格，可选。
        sort: 排序方式，latest（最新）/sales（销量）/price_asc（价格升序）/price_desc（价格降序）。
        page: 页码，从 1 开始。
        size: 每页数量。
    """
    return _search_products(get_client(), keyword, category_id, min_price, max_price, sort, page, size)


def _get_product_detail(client: BackendClient, product_id: int) -> dict:
    return unwrap(client.get(f"/api/products/{product_id}"))


@beta_tool
def get_product_detail(product_id: int) -> dict:
    """买家想看某个商品的详情、SKU 规格与库存时调用。product_id 为商品ID（数字）。"""
    return _get_product_detail(get_client(), product_id)


def _list_categories(client: BackendClient) -> dict:
    return unwrap(client.get("/api/categories"))


@beta_tool
def list_categories() -> dict:
    """买家想了解启用的商品分类（两级分类树）时调用，无参数。"""
    return _list_categories(get_client())
