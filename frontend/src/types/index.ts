export type Role = 'BUYER' | 'MERCHANT' | 'ADMIN'

export interface UserInfo {
  id: number
  username: string
  nickname?: string
  phone?: string
  avatar?: string
  role: Role
  status?: number
  createdAt?: string
}

export interface LoginResult {
  token: string
  user: UserInfo
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export interface PageQuery {
  current?: number
  size?: number
}

export interface Category {
  id: number
  parentId: number
  name: string
  icon?: string
  sort?: number
  status?: number
}

export interface StoreInfo {
  id: number
  userId: number
  name: string
  logo?: string
  description?: string
  status: 'PENDING' | 'ACTIVE' | 'REJECTED' | 'BANNED'
  rejectReason?: string
  createdAt?: string
  username?: string
}

export interface Sku {
  id: number
  productId: number
  specs: string
  price: number
  stock: number
  image?: string
}

export type ProductStatus = 'DRAFT' | 'ON_SALE' | 'OFF_SALE'

export interface Product {
  id: number
  storeId: number
  categoryId: number
  name: string
  subtitle?: string
  mainImage?: string
  detail?: string
  status: ProductStatus
  auditStatus: string
  sales: number
  createdAt?: string
  storeName?: string
  categoryName?: string
  skus?: Sku[]
  minPrice?: number
  maxPrice?: number
  totalStock?: number
}

export interface CartItem {
  id: number
  productId: number
  skuId: number
  storeId: number
  storeName?: string
  productName: string
  productImage?: string
  specs: string
  price: number
  stock: number
  quantity: number
  checked: number
  available?: boolean
}

export interface CartGroup {
  storeId: number
  storeName: string
  items: CartItem[]
}

export type OrderStatus =
  | 'PENDING_PAYMENT'
  | 'PENDING_SHIPMENT'
  | 'PENDING_RECEIPT'
  | 'COMPLETED'
  | 'CANCELLED'

export interface OrderItem {
  id: number
  orderId: number
  productId: number
  skuId: number
  storeId: number
  productName: string
  productImage?: string
  specs?: string
  price: number
  quantity: number
  subtotal: number
}

export interface Order {
  id: number
  orderNo: string
  userId: number
  buyerUsername?: string
  storeId: number
  storeName?: string
  totalAmount: number
  status: OrderStatus
  receiverName: string
  receiverPhone: string
  receiverAddress: string
  remark?: string
  payTime?: string
  shipTime?: string
  receiveTime?: string
  cancelTime?: string
  createdAt?: string
  items?: OrderItem[]
  itemCount?: number
}

export interface PayResult {
  success: boolean
  message: string
  order: Order
}
