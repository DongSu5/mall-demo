<template>
  <div v-loading="loading" class="page container">
    <div class="title-row">
      <h1 class="title">确认订单</h1>
      <span v-if="isBuyNow" class="stamp stamp--pay">立即购买，仅结算所选规格</span>
    </div>

    <div v-if="checkedItems.length" class="layout">
      <section class="surface form-panel">
        <div class="section-title">收货信息</div>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <el-form-item label="收货人" prop="receiverName">
            <el-input v-model="form.receiverName" placeholder="请输入收货人姓名" />
          </el-form-item>
          <el-form-item label="手机号" prop="receiverPhone">
            <el-input v-model="form.receiverPhone" placeholder="请输入手机号" />
          </el-form-item>
          <el-form-item label="收货地址" prop="receiverAddress">
            <el-input v-model="form.receiverAddress" type="textarea" :rows="2" placeholder="省 / 市 / 区 / 详细地址" />
          </el-form-item>
          <el-form-item label="订单备注">
            <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="255" show-word-limit placeholder="选填" />
          </el-form-item>
        </el-form>
      </section>

      <aside class="docket summary">
        <div class="summary-head">商品清单</div>
        <div class="summary-body">
          <div v-for="group in checkedGroups" :key="group.storeId" class="summary-group">
            <div class="summary-store">
              <span class="store-badge">店</span>
              <span class="store-name">{{ group.storeName }}</span>
              <span class="muted small">独立发货</span>
            </div>
            <div v-for="item in group.items" :key="item.id" class="summary-row">
              <span class="s-name">{{ item.productName }}</span>
              <span class="muted">×{{ item.quantity }}</span>
              <span class="price">{{ formatMoney(item.price * item.quantity) }}</span>
            </div>
            <div class="summary-sub muted">小计 ¥{{ formatMoney(storeTotal(group)) }}</div>
          </div>
        </div>

        <div class="summary-foot">
          <div class="summary-total">
            共 {{ checkedCount }} 件，合计
            <span class="price">{{ formatMoney(total) }}</span>
          </div>
          <el-button type="primary" size="large" class="submit" :loading="submitting" @click="submit">
            提交订单（{{ checkedGroups.length }} 笔）
          </el-button>
          <p class="hint muted">提交后将按商家自动拆单，随后可选择模拟支付。</p>
        </div>
      </aside>
    </div>

    <div v-else-if="!loading" class="empty-block surface">
      <p>{{ isBuyNow ? '立即购买的商品已失效或不存在' : '没有勾选任何商品' }}</p>
      <el-button link type="primary" @click="router.push('/shop/cart')">返回购物车</el-button>
    </div>

    <el-dialog v-model="payDialog" title="订单已创建" width="560px" :close-on-click-modal="false">
      <p class="dialog-tip muted">系统已按商家拆成 {{ createdOrders.length }} 笔订单，可逐笔模拟支付结果。</p>
      <div v-for="order in createdOrders" :key="order.id" class="pay-row">
        <div>
          <div class="pay-store">{{ order.storeName }}</div>
          <div class="muted small mono">{{ order.orderNo }} · ¥{{ formatMoney(order.totalAmount) }}</div>
        </div>
        <div class="pay-actions">
          <el-tag v-if="order.status !== 'PENDING_PAYMENT'" type="success" effect="plain">已处理</el-tag>
          <template v-else>
            <el-button size="small" @click="simulatePay(order, false)">模拟失败</el-button>
            <el-button size="small" type="primary" @click="simulatePay(order, true)">支付成功</el-button>
          </template>
        </div>
      </div>
      <template #footer>
        <el-button @click="goOrders">稍后支付</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { getCart } from '@/api/cart'
import { useCartStore } from '@/stores/cart'
import { createOrder, payOrder } from '@/api/order'
import { formatMoney } from '@/utils/format'
import type { CartGroup, CartItem, Order } from '@/types'

const router = useRouter()
const route = useRoute()
const cart = useCartStore()

const groups = ref<CartGroup[]>([])
const loading = ref(false)
const submitting = ref(false)
const payDialog = ref(false)
const createdOrders = ref<Order[]>([])
const formRef = ref<FormInstance>()

const form = reactive({
  receiverName: '',
  receiverPhone: '',
  receiverAddress: '',
  remark: ''
})

const rules: FormRules = {
  receiverName: [{ required: true, message: '请输入收货人', trigger: 'blur' }],
  receiverPhone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^\d{6,20}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  receiverAddress: [{ required: true, message: '请输入收货地址', trigger: 'blur' }]
}

const buyNowItemId = computed(() => {
  const raw = route.query.itemId
  return typeof raw === 'string' && raw ? Number(raw) : undefined
})
const isBuyNow = computed(() => buyNowItemId.value !== undefined)

function isSelected(item: CartItem) {
  if (!item.available) return false
  return isBuyNow.value ? item.id === buyNowItemId.value : item.checked === 1
}

const checkedItems = computed(() => groups.value.flatMap((group) => group.items).filter(isSelected))
const checkedGroups = computed(() =>
  groups.value
    .map((group) => ({ ...group, items: group.items.filter(isSelected) }))
    .filter((group) => group.items.length > 0)
)
const checkedCount = computed(() => checkedItems.value.reduce((sum, item) => sum + item.quantity, 0))
const total = computed(() => checkedItems.value.reduce((sum, item) => sum + item.price * item.quantity, 0))

function storeTotal(group: CartGroup & { items: CartItem[] }) {
  return group.items.reduce((sum, item) => sum + item.price * item.quantity, 0)
}

async function load() {
  loading.value = true
  try {
    groups.value = await getCart()
  } finally {
    loading.value = false
  }
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    createdOrders.value = await createOrder({
      receiverName: form.receiverName,
      receiverPhone: form.receiverPhone,
      receiverAddress: form.receiverAddress,
      remark: form.remark || undefined,
      cartItemIds: checkedItems.value.map((item) => item.id)
    })
    await cart.refresh()
    payDialog.value = true
  } finally {
    submitting.value = false
  }
}

async function simulatePay(order: Order, success: boolean) {
  const result = await payOrder(order.id, success)
  if (result.success) {
    order.status = result.order.status
    ElMessage.success(`${order.storeName} 支付成功`)
  } else {
    ElMessage.warning(result.message)
  }
}

function goOrders() {
  payDialog.value = false
  router.replace('/shop/orders')
}

onMounted(load)
</script>

<style scoped>
.title-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.title {
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 700;
}

.layout {
  display: grid;
  grid-template-columns: 1fr 420px;
  gap: 20px;
  align-items: start;
}

.form-panel {
  padding: 24px 26px;
}

.section-title {
  font-family: var(--font-display);
  font-size: 17px;
  font-weight: 700;
  margin-bottom: 18px;
}

.summary {
  position: sticky;
  top: 88px;
}

.summary-head {
  padding: 14px 22px;
  border-bottom: 1px solid var(--line);
  background: #fafaf7;
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 15px;
}

.summary-body {
  padding: 0 22px;
}

.summary-group {
  padding: 15px 0;
  border-bottom: 1px dashed var(--line-strong);
}

.summary-group:last-child {
  border-bottom: none;
}

.summary-store {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 14px;
  margin-bottom: 10px;
}

.store-badge {
  width: 19px;
  height: 19px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--indigo);
  color: var(--indigo);
  font-family: var(--font-display);
  font-size: 11px;
  border-radius: 4px;
  flex-shrink: 0;
}

.store-name {
  font-family: var(--font-display);
  font-weight: 700;
}

.summary-row {
  display: grid;
  grid-template-columns: 1fr 44px 90px;
  gap: 8px;
  font-size: 13px;
  padding: 4px 0;
}

.s-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.summary-row .price {
  text-align: right;
  font-size: 13px;
}

.summary-sub {
  text-align: right;
  font-size: 12px;
  margin-top: 4px;
}

.summary-foot {
  padding: 16px 22px 20px;
  border-top: 1px solid var(--line);
  background: #fafaf7;
}

.summary-total {
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  gap: 8px;
  padding-bottom: 14px;
  font-size: 14px;
}

.summary-total .price {
  font-size: 28px;
}

.submit {
  width: 100%;
}

.hint {
  font-size: 12px;
  margin-top: 10px;
  text-align: center;
}

.dialog-tip {
  font-size: 13px;
  margin-bottom: 12px;
}

.pay-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 14px;
  border: 1px solid var(--line);
  border-radius: 8px;
  margin-bottom: 10px;
}

.pay-store {
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 14px;
}

.small {
  font-size: 12px;
}

@media (max-width: 900px) {
  .layout {
    grid-template-columns: 1fr;
  }

  .summary {
    position: static;
  }
}
</style>
