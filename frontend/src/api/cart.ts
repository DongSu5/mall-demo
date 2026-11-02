import { request } from './http'
import type { CartGroup } from '@/types'

export function getCart() {
  return request<CartGroup[]>({ url: '/cart', method: 'get' })
}

export function addToCart(skuId: number, quantity: number) {
  return request<void>({ url: '/cart', method: 'post', data: { skuId, quantity } })
}

export function updateCartItem(id: number, data: { quantity?: number; checked?: number }) {
  return request<void>({ url: `/cart/${id}`, method: 'put', data })
}

export function removeCartItem(id: number) {
  return request<void>({ url: `/cart/${id}`, method: 'delete' })
}

export function getCartCount() {
  return request<{ count: number }>({ url: '/cart/count', method: 'get' })
}
