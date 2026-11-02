import { request } from './http'
import type { LoginResult, UserInfo } from '@/types'

export interface RegisterPayload {
  username: string
  password: string
  nickname?: string
}

export function login(payload: { username: string; password: string }) {
  return request<LoginResult>({ url: '/auth/login', method: 'post', data: payload })
}

export function register(payload: RegisterPayload) {
  return request<LoginResult>({ url: '/auth/register', method: 'post', data: payload })
}

export function fetchMe() {
  return request<UserInfo>({ url: '/auth/me', method: 'get' })
}
