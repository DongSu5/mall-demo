<template>
  <div class="category-page">
    <section class="panel toolbar">
      <div>
        <h3>商品分类</h3>
        <p class="muted small">分类支持两级，停用后买家端不可见。</p>
      </div>
      <el-button type="primary" @click="openCreate()">
        <el-icon><Plus /></el-icon>
        新建分类
      </el-button>
    </section>

    <section class="panel table-card">
      <el-table
        v-loading="loading"
        :data="tree"
        row-key="id"
        default-expand-all
        :tree-props="{ children: 'children' }"
        empty-text="还没有分类"
      >
        <el-table-column prop="name" label="分类名称" min-width="220" />
        <el-table-column label="图标" width="140">
          <template #default="{ row }">
            <span class="muted small">{{ row.icon || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="90" align="center" />
        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="openCreate(row)">添加子分类</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="dialog" :title="editing ? '编辑分类' : '新建分类'" width="460px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="form.name" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="上级分类">
          <el-select v-model="form.parentId" class="w-full">
            <el-option label="顶级分类" :value="0" />
            <el-option
              v-for="category in topLevel"
              :key="category.id"
              :label="category.name"
              :value="category.id"
              :disabled="category.id === editing?.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="form.icon" placeholder="选填，图标名或 URL" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { adminListCategories, createCategory, deleteCategory, updateCategory } from '@/api/category'
import type { Category } from '@/types'

type CategoryNode = Category & { children?: CategoryNode[] }

const categories = ref<Category[]>([])
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const editing = ref<Category | null>(null)
const formRef = ref<FormInstance>()

const form = reactive({
  name: '',
  parentId: 0,
  icon: '',
  sort: 0,
  status: 1
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }]
}

const tree = computed<CategoryNode[]>(() => {
  const nodes = new Map<number, CategoryNode>()
  categories.value.forEach((category) => nodes.set(category.id, { ...category }))
  const roots: CategoryNode[] = []
  nodes.forEach((node) => {
    const parent = nodes.get(node.parentId)
    if (parent) {
      parent.children = parent.children ?? []
      parent.children.push(node)
    } else {
      roots.push(node)
    }
  })
  return roots
})

const topLevel = computed(() => categories.value.filter((category) => !category.parentId))

async function load() {
  loading.value = true
  try {
    categories.value = await adminListCategories()
  } finally {
    loading.value = false
  }
}

function openCreate(parent?: Category) {
  editing.value = null
  form.name = ''
  form.parentId = parent?.id ?? 0
  form.icon = ''
  form.sort = 0
  form.status = 1
  dialog.value = true
}

function openEdit(category: Category) {
  editing.value = category
  form.name = category.name
  form.parentId = category.parentId || 0
  form.icon = category.icon || ''
  form.sort = category.sort ?? 0
  form.status = category.status ?? 1
  dialog.value = true
}

async function save() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = {
      name: form.name,
      parentId: form.parentId || 0,
      icon: form.icon || undefined,
      sort: form.sort,
      status: form.status
    }
    if (editing.value) {
      await updateCategory(editing.value.id, payload)
      ElMessage.success('分类已更新')
    } else {
      await createCategory(payload)
      ElMessage.success('分类已创建')
    }
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(category: Category) {
  await ElMessageBox.confirm(`确定删除分类「${category.name}」吗？`, '删除分类', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  })
  await deleteCategory(category.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.category-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 22px;
}

.toolbar h3 {
  font-size: 16px;
  margin-bottom: 4px;
}

.small {
  font-size: 12px;
}

.table-card {
  padding: 8px 20px 20px;
}

.w-full {
  width: 100%;
}
</style>
