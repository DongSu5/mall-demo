export function formatMoney(value: number | string | undefined | null): string {
  if (value === undefined || value === null || value === '') return '0.00'
  return Number(value).toFixed(2)
}

export function formatDateTime(value?: string): string {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 19)
}

export function parseSpecs(specs?: string): string {
  if (!specs) return ''
  try {
    const obj = JSON.parse(specs) as Record<string, string>
    const entries = Object.entries(obj)
    if (entries.length === 0) return ''
    return entries.map(([key, value]) => `${key}: ${value}`).join(' / ')
  } catch {
    return specs
  }
}

export const ORDER_STATUS_TEXT: Record<string, string> = {
  PENDING_PAYMENT: '待支付',
  PENDING_SHIPMENT: '待发货',
  PENDING_RECEIPT: '待收货',
  COMPLETED: '已完成',
  CANCELLED: '已取消'
}

export const ORDER_STATUS_TAG: Record<string, 'info' | 'warning' | 'primary' | 'success' | 'danger'> = {
  PENDING_PAYMENT: 'warning',
  PENDING_SHIPMENT: 'primary',
  PENDING_RECEIPT: 'primary',
  COMPLETED: 'success',
  CANCELLED: 'info'
}

export const PRODUCT_STATUS_TEXT: Record<string, string> = {
  DRAFT: '草稿',
  ON_SALE: '在售',
  OFF_SALE: '已下架'
}

export const STORE_STATUS_TEXT: Record<string, string> = {
  PENDING: '待审核',
  ACTIVE: '营业中',
  REJECTED: '已驳回',
  BANNED: '已封禁'
}

export const STORE_STATUS_TAG: Record<string, 'info' | 'warning' | 'success' | 'danger'> = {
  PENDING: 'warning',
  ACTIVE: 'success',
  REJECTED: 'danger',
  BANNED: 'info'
}

export const ROLE_TEXT: Record<string, string> = {
  BUYER: '买家',
  MERCHANT: '商家',
  ADMIN: '平台管理员'
}
