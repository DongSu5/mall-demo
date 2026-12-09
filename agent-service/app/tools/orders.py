from anthropic import beta_tool

from app.backend import BackendClient, get_client, unwrap


def _list_orders(client: BackendClient, status, page: int, size: int) -> dict:
    params = {"status": status, "current": page, "size": size}
    params = {k: v for k, v in params.items() if v is not None}
    return unwrap(client.get("/api/orders", params=params))


@beta_tool
def list_orders(status: str | None = None, page: int = 1, size: int = 10) -> dict:
    """买家想查看自己的订单列表时调用。

    Args:
        status: 订单状态，可选。取 PENDING_PAYMENT/PENDING_SHIPMENT/PENDING_RECEIPT/COMPLETED/CANCELLED，省略则查全部。
        page: 页码，从 1 开始。
        size: 每页数量。
    """
    return _list_orders(get_client(), status, page, size)


def _get_order_detail(client: BackendClient, order_id: int) -> dict:
    return unwrap(client.get(f"/api/orders/{order_id}"))


@beta_tool
def get_order_detail(order_id: int) -> dict:
    """买家想查看某笔订单的详情与状态时间线时调用。order_id 为订单ID（数字）。"""
    return _get_order_detail(get_client(), order_id)
