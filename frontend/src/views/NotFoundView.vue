<template>
  <div class="not-found">
    <div class="code">404</div>
    <h1>页面走丢了</h1>
    <p class="muted">你访问的地址不存在，或者已经被移动。</p>
    <div class="actions">
      <el-button type="primary" @click="router.push('/shop')">回到商城</el-button>
      <el-button @click="router.back()">返回上一页</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<style scoped>
.not-found {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 24px;
  text-align: center;
  background: #f7f8fa;
}

.code {
  font-size: 96px;
  font-weight: 800;
  line-height: 1;
  color: var(--brand);
  letter-spacing: 4px;
}

h1 {
  font-size: 24px;
}

p {
  font-size: 14px;
}

.actions {
  display: flex;
  gap: 12px;
  margin-top: 14px;
}
</style>
