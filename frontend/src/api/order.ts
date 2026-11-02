import { request } from './http'
import type { Order, PageResult, PayResult } from '@/types'

export interface CreateOrderPayload {
  receiverName: string
  receiverPhone: string
  receiverAddress: string
  remark?: string
  cartItemIds?: number[]
}

export function createOrder(data: CreateOrderPayload) {
  return request<Order[]>({ url: '/orders', method: 'post', data })
}

export function myOrders(params: { status?: string; current?: number; size?: number }) {
  return request<PageResult<Order>>({ url: '/orders', method: 'get', params })
}

export function getOrder(id: number) {
  return request<Order>({ url: `/orders/${id}`, method: 'get' })
}

export function payOrder(id: number, success = true) {
  return request<PayResult>({ url: `/orders/${id}/pay`, method: 'post', data: { success } })
}

export function cancelOrder(id: number) {
  return request<void>({ url: `/orders/${id}/cancel`, method: 'post' })
}

export function confirmOrder(id: number) {
  return request<void>({ url: `/orders/${id}/confirm`, method: 'post' })
}

export function merchantOrders(params: { status?: string; current?: number; size?: number }) {
  return request<PageResult<Order>>({ url: '/merchant/orders', method: 'get', params })
}

export function shipOrder(id: number) {
  return request<void>({ url: `/merchant/orders/${id}/ship`, method: 'post' })
}

export function adminOrders(params: { status?: string; current?: number; size?: number }) {
  return request<PageResult<Order>>({ url: '/admin/orders', method: 'get', params })
}
