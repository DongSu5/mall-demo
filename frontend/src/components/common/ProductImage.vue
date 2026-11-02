<template>
  <div class="product-image">
    <el-image v-if="src" :src="src" fit="cover" class="img">
      <template #error>
        <div class="thumb-placeholder">{{ initial }}</div>
      </template>
    </el-image>
    <div v-else class="thumb-placeholder">{{ initial }}</div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  src?: string
  name?: string
}>()

const initial = computed(() => (props.name || '?').trim().slice(0, 1))
</script>

<style scoped>
.product-image {
  width: 100%;
  height: 100%;
  overflow: hidden;
}

.img {
  width: 100%;
  height: 100%;
  display: block;
}
</style>
