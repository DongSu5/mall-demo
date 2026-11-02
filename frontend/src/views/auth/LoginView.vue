<template>
  <div class="auth-page">
    <div class="auth-card">
      <section class="auth-aside">
        <div class="aside-brand">
          <span class="aside-seal">优</span>
          <span class="aside-word">优选商城</span>
        </div>
        <h1>好物，来自每一家好店。</h1>
        <p class="aside-desc">多商家电商练手项目 —— 买家、商家、平台，三种角色一套系统。</p>
        <ul class="aside-list">
          <li>商品搜索与分类浏览</li>
          <li>购物车按店铺自动分组</li>
          <li>下单按商家自动拆单</li>
          <li>订单状态全程跟踪</li>
        </ul>
      </section>

      <section class="auth-form">
        <h2>登录</h2>
        <p class="muted intro">欢迎回来，请登录你的账号</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent>
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" size="large" placeholder="请输入用户名" :prefix-icon="User" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              size="large"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              @keyup.enter="submit"
            />
          </el-form-item>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">
            登录
          </el-button>
        </el-form>

        <div class="switch">
          还没有账号？
          <router-link to="/register">立即注册</router-link>
          <router-link to="/shop" class="back">先去逛逛</router-link>
        </div>

        <div class="demo">
          演示账号：admin / admin123 · merchant1 / merchant123 · buyer1 / buyer123
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

function homeByRole() {
  if (auth.isAdmin) return '/admin'
  if (auth.isMerchant) return '/merchant'
  return '/shop'
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await auth.login({ ...form })
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    await router.replace(redirect || homeByRole())
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 20px;
  background:
    radial-gradient(circle at 12% 18%, rgba(43, 70, 110, 0.09), transparent 44%),
    radial-gradient(circle at 88% 82%, rgba(184, 58, 34, 0.06), transparent 40%),
    var(--paper);
}

.auth-card {
  width: min(960px, 100%);
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(16, 24, 40, 0.06);
}

.auth-aside {
  padding: 52px 48px;
  color: #fff;
  background:
    radial-gradient(circle at 80% 12%, rgba(255, 255, 255, 0.08), transparent 46%),
    linear-gradient(150deg, #1d3354 0%, #22395a 55%, #2b466e 100%);
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.aside-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 32px;
}

.aside-seal {
  width: 38px;
  height: 38px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--cinnabar);
  color: #fff;
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 22px;
  border-radius: 7px;
  box-shadow: inset 0 0 0 1.5px rgba(255, 255, 255, 0.26);
}

.aside-word {
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 20px;
  letter-spacing: 1px;
}

.auth-aside h1 {
  font-family: var(--font-display);
  font-size: 30px;
  line-height: 1.35;
  font-weight: 700;
  margin-bottom: 14px;
}

.aside-desc {
  color: #b9c3d1;
  line-height: 1.8;
  font-size: 14px;
  margin-bottom: 28px;
}

.aside-list {
  list-style: none;
  padding: 0;
  margin: 0;
  display: grid;
  gap: 13px;
  font-size: 14px;
  color: #e0e6ee;
}

.aside-list li::before {
  content: '';
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--cinnabar);
  margin-right: 12px;
  vertical-align: 1px;
}

.auth-form {
  padding: 52px 48px;
}

.auth-form h2 {
  font-family: var(--font-display);
  font-size: 26px;
  font-weight: 700;
  margin-bottom: 6px;
}

.intro {
  margin-bottom: 28px;
  font-size: 14px;
}

.submit {
  width: 100%;
  margin-top: 8px;
  letter-spacing: 6px;
}

.switch {
  margin-top: 20px;
  font-size: 14px;
  color: var(--muted);
  display: flex;
  align-items: center;
  gap: 6px;
}

.switch a {
  color: var(--indigo);
  font-weight: 600;
}

.switch .back {
  margin-left: auto;
  color: var(--muted);
  font-weight: 400;
}

.demo {
  margin-top: 24px;
  padding: 12px 14px;
  border-radius: 8px;
  background: var(--indigo-soft);
  color: var(--indigo-deep);
  font-size: 12px;
  line-height: 1.8;
}

@media (max-width: 760px) {
  .auth-card {
    grid-template-columns: 1fr;
  }

  .auth-aside {
    display: none;
  }

  .auth-form {
    padding: 40px 26px;
  }
}
</style>
