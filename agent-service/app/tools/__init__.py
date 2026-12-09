from app.tools.cart import get_cart
from app.tools.catalog import get_product_detail, list_categories, search_products
from app.tools.orders import get_order_detail, list_orders

BUYER_TOOLS = [
    search_products,
    get_product_detail,
    list_categories,
    get_cart,
    list_orders,
    get_order_detail,
]
