import { request } from './http'
import type { PageResult, UserInfo } from '@/types'

export function adminUsers(params: { keyword?: string; role?: string; current?: number; size?: number }) {
  return request<PageResult<UserInfo>>({ url: '/admin/users', method: 'get', params })
}

export function updateUserStatus(id: number, status: number) {
  return request<void>({ url: `/admin/users/${id}/status`, method: 'put', data: { status } })
}
