import { request } from './http'
import type { PageResult, StoreInfo } from '@/types'

export interface StorePayload {
  name: string
  logo?: string
  description?: string
}

export function myStore() {
  return request<StoreInfo | null>({ url: '/stores/my', method: 'get' })
}

export function applyStore(data: StorePayload) {
  return request<StoreInfo>({ url: '/stores/apply', method: 'post', data })
}

export function updateMyStore(data: StorePayload) {
  return request<StoreInfo>({ url: '/stores/my', method: 'put', data })
}

export function adminStores(params: { status?: string; current?: number; size?: number }) {
  return request<PageResult<StoreInfo>>({ url: '/admin/merchants', method: 'get', params })
}

export function approveStore(id: number) {
  return request<void>({ url: `/admin/merchants/${id}/approve`, method: 'post' })
}

export function rejectStore(id: number, reason?: string) {
  return request<void>({ url: `/admin/merchants/${id}/reject`, method: 'post', data: { reason } })
}
