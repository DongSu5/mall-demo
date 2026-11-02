/**
 * 端到端 API 冒烟测试（需要后端已启动，默认 http://localhost:8080）。
 * 覆盖：注册 → 申请开店 → 平台审核 → 角色即时生效 → 浏览商品 → 加购 → 拆单下单 → 支付 → 发货 → 收货。
 *
 * 运行：node scripts/api-smoke.mjs
 */
const BASE = process.env.API_BASE ?? 'http://localhost:8080/api'

let passed = 0
let failed = 0

function assert(condition, message) {
  if (condition) {
    passed++
    console.log(`  ✓ ${message}`)
  } else {
    failed++
    console.error(`  ✗ ${message}`)
  }
}

async function api(path, { method = 'GET', body, token } = {}) {
  const response = await fetch(BASE + path, {
    method,
    headers: {
      ...(body ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {})
    },
    body: body ? JSON.stringify(body) : undefined
  })
  const payload = await response.json().catch(() => null)
  if (!response.ok) {
    throw new Error(`${method} ${path} -> HTTP ${response.status} ${JSON.stringify(payload)}`)
  }
  if (payload && payload.code !== 200) {
    throw new Error(`${method} ${path} -> code ${payload.code} ${payload.message}`)
  }
  return payload.data
}

const suffix = Date.now().toString(36)

async function main() {
  console.log('1. 注册买家与商家账号')
  const buyerUsername = `b${suffix}`
  const sellerUsername = `s${suffix}`
  const buyer = await api('/auth/register', {
    method: 'POST',
    body: { username: buyerUsername, password: 'buyer123', nickname: '冒烟买家' }
  })
  assert(buyer.user.role === 'BUYER', `新用户默认角色为 BUYER（${buyerUsername}）`)
  const seller = await api('/auth/register', {
    method: 'POST',
    body: { username: sellerUsername, password: 'seller123', nickname: '冒烟商家' }
  })
  assert(seller.user.role === 'BUYER', `申请开店前仍是 BUYER（${sellerUsername}）`)

  console.log('2. 买家申请开店')
  const store = await api('/stores/apply', {
    method: 'POST',
    token: seller.token,
    body: { name: `冒烟小店 ${suffix}`, description: 'API 冒烟测试创建的店铺' }
  })
  assert(store.status === 'PENDING', '店铺申请进入待审核状态')

  console.log('3. 平台管理员审核')
  const admin = await api('/auth/login', {
    method: 'POST',
    body: { username: 'admin', password: 'admin123' }
  })
  const pending = await api('/admin/merchants?status=PENDING&current=1&size=50', { token: admin.token })
  const application = pending.records.find((item) => item.id === store.id)
  assert(!!application, '管理员能在待审核列表看到申请')
  await api(`/admin/merchants/${store.id}/approve`, { method: 'POST', token: admin.token })

  const users = await api(`/admin/users?keyword=${sellerUsername}&current=1&size=10`, { token: admin.token })
  assert(users.records[0]?.status === 1, '用户列表返回 status 字段')

  console.log('4. 旧 token 立即获得商家权限（角色以数据库为准）')
  const sellerProducts = await api('/merchant/products?current=1&size=10', { token: seller.token })
  assert(Array.isArray(sellerProducts.records), '商家 token 可直接访问 /merchant/products')
  const myStore = await api('/stores/my', { token: seller.token })
  assert(myStore.status === 'ACTIVE', '店铺状态变为 ACTIVE')

  console.log('5. 买家浏览与加购')
  const products = await api('/products?current=1&size=5')
  assert(products.records.length > 0, '商品搜索有结果')
  const product = await api(`/products/${products.records[0].id}`)
  const sku = product.skus.find((item) => item.stock > 0)
  assert(!!sku, '商品存在有库存的 SKU')
  await api('/cart', { method: 'POST', token: buyer.token, body: { skuId: sku.id, quantity: 1 } })
  const cart = await api('/cart', { token: buyer.token })
  assert(cart.length > 0 && cart[0].items.length > 0, '购物车按店铺分组返回')

  console.log('6. 下单 → 模拟支付')
  const cartItemIds = cart.flatMap((group) => group.items).map((item) => item.id)
  const orders = await api('/orders', {
    method: 'POST',
    token: buyer.token,
    body: {
      receiverName: '张三',
      receiverPhone: '13800000000',
      receiverAddress: '上海市浦东新区测试路 1 号',
      remark: 'API 冒烟测试',
      cartItemIds
    }
  })
  assert(orders.length >= 1, `按商家拆单生成 ${orders.length} 笔订单`)
  const paid = await api(`/orders/${orders[0].id}/pay`, {
    method: 'POST',
    token: buyer.token,
    body: { success: true }
  })
  assert(paid.success && paid.order.status === 'PENDING_SHIPMENT', '支付成功后进入待发货')

  console.log('7. 商家发货 → 买家收货')
  let merchant = null
  for (const username of ['merchant1', 'merchant2']) {
    const candidate = await api('/auth/login', {
      method: 'POST',
      body: { username, password: 'merchant123' }
    })
    const candidateOrders = await api('/merchant/orders?current=1&size=50', { token: candidate.token })
    if (candidateOrders.records.some((item) => item.id === orders[0].id)) {
      merchant = candidate
      break
    }
  }
  assert(!!merchant, '对应店铺的商家能看到自己的订单')
  await api(`/merchant/orders/${orders[0].id}/ship`, { method: 'POST', token: merchant.token })
  await api(`/orders/${orders[0].id}/confirm`, { method: 'POST', token: buyer.token })
  const finished = await api(`/orders/${orders[0].id}`, { token: buyer.token })
  assert(finished.status === 'COMPLETED', '确认收货后订单完成')
  assert(!!finished.payTime && !!finished.shipTime && !!finished.receiveTime, '支付/发货/收货时间均已记录')

  console.log('8. 下单后可再次购买同一 SKU（购物车唯一索引回归）')
  await api('/cart', { method: 'POST', token: buyer.token, body: { skuId: sku.id, quantity: 1 } })
  const cartAgain = await api('/cart', { token: buyer.token })
  const readded = cartAgain.flatMap((group) => group.items).find((item) => item.skuId === sku.id)
  assert(!!readded && readded.quantity === 1, '已购买过的 SKU 可以重新加入购物车')

  console.log(`\n结果：${passed} passed, ${failed} failed`)
  if (failed > 0) process.exitCode = 1
}

main().catch((error) => {
  console.error('\n冒烟测试中断：', error.message)
  process.exitCode = 1
})
