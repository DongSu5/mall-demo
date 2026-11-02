import { request } from './http'
import type { PageResult, Product, ProductStatus } from '@/types'

export interface ProductQuery {
  keyword?: string
  categoryId?: number
  minPrice?: number
  maxPrice?: number
  sort?: 'latest' | 'sales' | 'priceAsc' | 'priceDesc'
  current?: number
  size?: number
}

export interface SkuPayload {
  specs?: string
  price: number
  stock: number
  image?: string
}

export interface ProductPayload {
  categoryId: number
  name: string
  subtitle?: string
  mainImage?: string
  detail?: string
  status?: ProductStatus
  skus: SkuPayload[]
}

export function searchProducts(params: ProductQuery) {
  return request<PageResult<Product>>({ url: '/products', method: 'get', params })
}

export function getProduct(id: number) {
  return request<Product>({ url: `/products/${id}`, method: 'get' })
}

export function merchantProducts(params: { keyword?: string; status?: string; current?: number; size?: number }) {
  return request<PageResult<Product>>({ url: '/merchant/products', method: 'get', params })
}

export function getMerchantProduct(id: number) {
  return request<Product>({ url: `/merchant/products/${id}`, method: 'get' })
}

export function createProduct(data: ProductPayload) {
  return request<Product>({ url: '/merchant/products', method: 'post', data })
}

export function updateProduct(id: number, data: ProductPayload) {
  return request<Product>({ url: `/merchant/products/${id}`, method: 'put', data })
}

export function deleteProduct(id: number) {
  return request<void>({ url: `/merchant/products/${id}`, method: 'delete' })
}

export function updateProductStatus(id: number, status: ProductStatus) {
  return request<void>({ url: `/merchant/products/${id}/status`, method: 'put', data: { status } })
}

export function adminProducts(params: { keyword?: string; status?: string; current?: number; size?: number }) {
  return request<PageResult<Product>>({ url: '/admin/products', method: 'get', params })
}

export function adminOffSale(id: number) {
  return request<void>({ url: `/admin/products/${id}/off-sale`, method: 'put' })
}
