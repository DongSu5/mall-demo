from app.tools.cart import _get_cart
from app.tools.catalog import _get_product_detail, _list_categories, _search_products
from app.tools.orders import _get_order_detail, _list_orders


class FakeClient:
    def __init__(self, data):
        self.data = data
        self.calls = []

    def get(self, path, params=None):
        self.calls.append((path, params))
        return {"code": 200, "message": "ok", "data": self.data}


def test_search_products_params():
    f = FakeClient({"records": [], "total": 0, "current": 1, "size": 12})
    _search_products(f, "杯", None, None, None, "latest", 1, 12)
    path, params = f.calls[0]
    assert path == "/api/products"
    assert params == {"keyword": "杯", "sort": "latest", "current": 1, "size": 12}


def test_search_products_returns_data():
    data = {"records": [{"id": 1}], "total": 1, "current": 1, "size": 12}
    f = FakeClient(data)
    assert _search_products(f, "杯", None, None, None, "latest", 1, 12) == data


def test_get_product_detail():
    data = {"id": 1, "name": "杯"}
    f = FakeClient(data)
    assert _get_product_detail(f, 1) == data
    assert f.calls[0][0] == "/api/products/1"


def test_list_categories():
    data = [{"id": 1, "name": "数码"}]
    f = FakeClient(data)
    assert _list_categories(f) == data
    assert f.calls[0][0] == "/api/categories"


def test_get_cart():
    data = [{"storeId": 1, "items": []}]
    f = FakeClient(data)
    assert _get_cart(f) == data
    assert f.calls[0][0] == "/api/cart"


def test_list_orders_defaults():
    data = {"records": [], "total": 0, "current": 1, "size": 10}
    f = FakeClient(data)
    _list_orders(f, None, 1, 10)
    assert f.calls[0] == ("/api/orders", {"current": 1, "size": 10})


def test_get_order_detail():
    data = {"id": 100}
    f = FakeClient(data)
    assert _get_order_detail(f, 100) == data
    assert f.calls[0][0] == "/api/orders/100"


def test_dispatch_tool_routes_to_handler():
    from app.backend import set_client
    from app.tools import dispatch_tool

    f = FakeClient({"records": [], "total": 0, "current": 1, "size": 12})
    set_client(f)
    result = dispatch_tool("search_products", {"keyword": "杯"})
    assert result == f.data
    path, params = f.calls[0]
    assert path == "/api/products"
    assert params == {"keyword": "杯", "sort": "latest", "current": 1, "size": 12}


def test_tool_schemas_match_handlers():
    from app.tools import TOOL_HANDLERS, TOOL_SCHEMAS

    names = [t["function"]["name"] for t in TOOL_SCHEMAS]
    assert len(names) == 6
    assert set(names) == set(TOOL_HANDLERS.keys())
