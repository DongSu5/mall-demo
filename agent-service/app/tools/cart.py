from anthropic import beta_tool

from app.backend import BackendClient, get_client, unwrap


def _get_cart(client: BackendClient) -> dict:
    return unwrap(client.get("/api/cart"))


@beta_tool
def get_cart() -> dict:
    """买家想查看自己的购物车（按店铺分组）时调用，无参数。"""
    return _get_cart(get_client())
