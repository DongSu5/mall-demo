import pytest

from app.backend import BackendError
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

    def post(self, path, json=None):
        self.calls.append(("POST", path, json))
        return {"code": 200, "message": "ok", "data": self.data}

    def put(self, path, json=None):
        self.calls.append(("PUT", path, json))
        return {"code": 200, "message": "ok", "data": self.data}

    def delete(self, path):
        self.calls.append(("DELETE", path, None))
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
    from app.tools import BUYER_TOOL_HANDLERS, dispatch_tool

    f = FakeClient({"records": [], "total": 0, "current": 1, "size": 12})
    set_client(f)
    result = dispatch_tool(BUYER_TOOL_HANDLERS, "search_products", {"keyword": "杯"})
    assert result == f.data
    path, params = f.calls[0]
    assert path == "/api/products"
    assert params == {"keyword": "杯", "sort": "latest", "current": 1, "size": 12}


def test_tool_schemas_match_handlers():
    from app.tools import (
        BUYER_TOOL_HANDLERS,
        BUYER_TOOL_SCHEMAS,
        MERCHANT_TOOL_HANDLERS,
        MERCHANT_TOOL_SCHEMAS,
    )

    buyer_names = [t["function"]["name"] for t in BUYER_TOOL_SCHEMAS]
    assert len(buyer_names) == 6
    assert set(buyer_names) == set(BUYER_TOOL_HANDLERS.keys())

    merchant_names = [t["function"]["name"] for t in MERCHANT_TOOL_SCHEMAS]
    assert len(merchant_names) == 13
    assert set(merchant_names) == set(MERCHANT_TOOL_HANDLERS.keys())


def test_merchant_list_my_products():
    data = {"records": [{"id": 1, "name": "杯"}], "total": 1}
    f = FakeClient(data)
    from app.tools.merchant import _list_my_products

    assert _list_my_products(f, None, None, 1, 10) == data
    assert f.calls[0] == ("/api/merchant/products", {"current": 1, "size": 10})


def test_merchant_get_product_detail():
    f = FakeClient({"id": 9})
    from app.tools.merchant import _get_product_detail

    assert _get_product_detail(f, 9) == {"id": 9}
    assert f.calls[0][0] == "/api/merchant/products/9"


def test_merchant_list_orders():
    data = {"records": [], "total": 0}
    f = FakeClient(data)
    from app.tools.merchant import _list_orders

    _list_orders(f, "PENDING_SHIPMENT", 1, 10)
    assert f.calls[0] == ("/api/merchant/orders", {"status": "PENDING_SHIPMENT", "current": 1, "size": 10})


def test_merchant_get_order_detail_found():
    f = FakeClient({"records": [{"id": 5, "orderNo": "X"}], "total": 1})
    from app.tools.merchant import _get_order_detail

    assert _get_order_detail(f, 5) == {"id": 5, "orderNo": "X"}


def test_merchant_get_order_detail_not_found():
    f = FakeClient({"records": [], "total": 0})
    from app.tools.merchant import _get_order_detail

    with pytest.raises(BackendError, match="订单不存在"):
        _get_order_detail(f, 999)


def test_merchant_iter_all_orders_paginates():
    class PagedClient:
        def __init__(self):
            self.calls = []

        def get(self, path, params=None):
            self.calls.append((path, params))
            current = params["current"]
            if current == 1:
                data = {"records": [{"id": 1}, {"id": 2}], "total": 3}
            else:
                data = {"records": [{"id": 3}], "total": 3}
            return {"code": 200, "message": "ok", "data": data}

    from app.tools.merchant import _iter_all_orders

    c = PagedClient()
    assert [o["id"] for o in _iter_all_orders(c)] == [1, 2, 3]
    assert [call[1]["current"] for call in c.calls] == [1, 2]


def test_get_store_stats_counts():
    class StatsClient(FakeClient):
        def get(self, path, params=None):
            self.calls.append((path, params))
            if path == "/api/merchant/products" and not params.get("status"):
                data = {"records": [], "total": 5}
            elif path == "/api/merchant/products":
                data = {"records": [], "total": 3}
            elif params.get("status") == "PENDING_SHIPMENT":
                data = {"records": [], "total": 2}
            else:
                data = {"records": [], "total": 4}
            return {"code": 200, "data": data}

    from app.tools.merchant import _get_store_stats

    assert _get_store_stats(StatsClient({})) == {
        "product_total": 5, "on_sale": 3, "pending_shipment": 2, "completed": 4,
    }


def test_sales_query_by_product():
    f = FakeClient({"records": [
        {"id": 1, "createdAt": "2026-12-01T10:00:00",
         "items": [{"productName": "杯", "quantity": 2, "subtotal": 178.0}]},
    ], "total": 1})
    from app.tools.merchant import _sales_query

    assert _sales_query(f, "product") == {
        "items": [{"product_name": "杯", "quantity": 2, "subtotal": 178.0}],
    }


def test_sales_query_by_day():
    f = FakeClient({"records": [
        {"id": 1, "createdAt": "2026-12-01T10:00:00", "totalAmount": 100.0},
        {"id": 2, "createdAt": "2026-12-01T11:00:00", "totalAmount": 50.0},
        {"id": 3, "createdAt": "2026-12-02T09:00:00", "totalAmount": 200.0},
    ], "total": 3})
    from app.tools.merchant import _sales_query

    assert _sales_query(f, "day") == {
        "items": [
            {"date": "2026-12-01", "orders": 2, "subtotal": 150.0},
            {"date": "2026-12-02", "orders": 1, "subtotal": 200.0},
        ],
    }


def test_sales_query_empty():
    f = FakeClient({"records": [], "total": 0})
    from app.tools.merchant import _sales_query

    assert _sales_query(f, "day") == {"items": []}


def test_create_product_draft_returns_dict(monkeypatch):
    class FakeDraft:
        def model_dump(self):
            return {"name": "保温杯", "price": 89, "stock": 100}

    monkeypatch.setattr(
        "app.tools.merchant.generate_product_draft",
        lambda description, category_id, category_name=None: FakeDraft(),
    )
    from app.tools.merchant import _create_product_draft

    assert _create_product_draft(None, "500ml 保温杯", 3) == {
        "name": "保温杯", "price": 89, "stock": 100,
    }


def test_publish_product_builds_body():
    f = FakeClient({"id": 1, "name": "杯"})
    from app.tools.merchant import _publish_product

    _publish_product(f, 3, "保温杯", 89, 100, subtitle="s", status="DRAFT")
    method, path, body = f.calls[0]
    assert (method, path) == ("POST", "/api/merchant/products")
    assert body["categoryId"] == 3
    assert body["name"] == "保温杯"
    assert body["status"] == "DRAFT"
    assert body["skus"] == [{"specs": "{}", "price": 89, "stock": 100}]


def test_edit_product_puts():
    f = FakeClient({"id": 1})
    from app.tools.merchant import _edit_product

    _edit_product(f, 1, 3, "保温杯", 89, 100)
    method, path, body = f.calls[0]
    assert (method, path) == ("PUT", "/api/merchant/products/1")
    assert body["skus"] == [{"specs": "{}", "price": 89, "stock": 100}]


def test_delete_product():
    f = FakeClient(None)
    from app.tools.merchant import _delete_product

    _delete_product(f, 7)
    method, path, _ = f.calls[0]
    assert (method, path) == ("DELETE", "/api/merchant/products/7")


def test_set_product_status():
    f = FakeClient(None)
    from app.tools.merchant import _set_product_status

    _set_product_status(f, 7, "ON_SALE")
    method, path, body = f.calls[0]
    assert (method, path) == ("PUT", "/api/merchant/products/7/status")
    assert body == {"status": "ON_SALE"}


def test_ship_order():
    f = FakeClient(None)
    from app.tools.merchant import _ship_order

    _ship_order(f, 9)
    method, path, _ = f.calls[0]
    assert (method, path) == ("POST", "/api/merchant/orders/9/ship")
