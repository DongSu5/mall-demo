<template>
  <div class="auth-page">
    <div class="auth-card">
      <section class="auth-aside">
        <div class="aside-brand">
          <span class="aside-seal">优</span>
          <span class="aside-word">优选商城</span>
        </div>
        <h1>加入我们，开启你的好物之旅。</h1>
        <p class="aside-desc">注册即成为买家。想开店卖货？注册后进入商家中心提交入驻申请即可。</p>
        <ul class="aside-list">
          <li>一键注册，立即开始购物</li>
          <li>可申请开店，拥有自己的店铺</li>
          <li>平台审核通过后即可上架商品</li>
        </ul>
      </section>

      <section class="auth-form">
        <h2>注册</h2>
        <p class="muted intro">创建你的账号，默认角色为买家</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent>
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" size="large" placeholder="3-20 位字母、数字或下划线" :prefix-icon="User" />
          </el-form-item>
          <el-form-item label="昵称" prop="nickname">
            <el-input v-model="form.nickname" size="large" placeholder="选填，默认与用户名相同" :prefix-icon="Avatar" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              size="large"
              placeholder="6-32 位密码"
              :prefix-icon="Lock"
            />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              show-password
              size="large"
              placeholder="请再次输入密码"
              :prefix-icon="Lock"
              @keyup.enter="submit"
            />
          </el-form-item>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">
            注册并登录
          </el-button>
        </el-form>

        <div class="switch">
          已有账号？
          <router-link to="/login">去登录</router-link>
          <router-link to="/shop" class="back">先去逛逛</router-link>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Avatar, Lock, User } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: ''
})

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度需在 3-20 个字符之间', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '只能包含字母、数字和下划线', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需在 6-32 个字符之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== form.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await auth.register({
      username: form.username,
      password: form.password,
      nickname: form.nickname || undefined
    })
    ElMessage.success('注册成功，已自动登录')
    await router.replace('/shop')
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
  padding: 48px 46px;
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
  font-size: 28px;
  line-height: 1.4;
  font-weight: 700;
  margin-bottom: 14px;
}

.aside-desc {
  color: #b9c3d1;
  line-height: 1.8;
  font-size: 14px;
  margin-bottom: 26px;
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
  padding: 44px 48px;
}

.auth-form h2 {
  font-family: var(--font-display);
  font-size: 26px;
  font-weight: 700;
  margin-bottom: 6px;
}

.intro {
  margin-bottom: 24px;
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
