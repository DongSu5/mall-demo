import { request } from './http'
import type { Category } from '@/types'

export interface CategoryPayload {
  parentId?: number
  name: string
  icon?: string
  sort?: number
  status?: number
}

export function listCategories() {
  return request<Category[]>({ url: '/categories', method: 'get' })
}

export function adminListCategories() {
  return request<Category[]>({ url: '/admin/categories', method: 'get' })
}

export function createCategory(data: CategoryPayload) {
  return request<Category>({ url: '/admin/categories', method: 'post', data })
}

export function updateCategory(id: number, data: CategoryPayload) {
  return request<Category>({ url: `/admin/categories/${id}`, method: 'put', data })
}

export function deleteCategory(id: number) {
  return request<void>({ url: `/admin/categories/${id}`, method: 'delete' })
}
