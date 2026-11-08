<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <div class="header-row">
          <span class="card-title">科室管理</span>
          <el-button type="primary" size="small" @click="openCreate">新增科室</el-button>
        </div>
      </template>

      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索科室名称或编码"
          clearable
          style="width: 240px"
          @keyup.enter="loadData"
          @clear="loadData"
        />
        <el-button type="primary" @click="loadData">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </div>

      <el-table :data="depts" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="deptName" label="科室名称" width="160" />
        <el-table-column prop="deptCode" label="科室编码" width="150" />
        <el-table-column prop="description" label="简介" min-width="220" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
            <el-button
              v-if="row.status === 1"
              type="danger"
              link
              @click="handleDisable(row)"
            >
              停用
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && depts.length === 0" description="暂无科室" />
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑科室' : '新增科室'"
      width="520px"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="科室名称" prop="deptName">
          <el-input v-model="form.deptName" maxlength="50" placeholder="例如：内科" />
        </el-form-item>
        <el-form-item label="科室编码" prop="deptCode">
          <el-input v-model="form.deptCode" maxlength="50" placeholder="例如：INTERNAL" />
        </el-form-item>
        <el-form-item label="科室简介" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="科室简介"
          />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listAdminDepts,
  createDept,
  updateDept,
  disableDept
} from '../../api/admin'

const depts = ref([])
const loading = ref(false)
const keyword = ref('')

const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref(null)
const formRef = ref()

const form = reactive({
  deptName: '',
  deptCode: '',
  description: '',
  status: 1
})

const rules = {
  deptName: [{ required: true, message: '请输入科室名称', trigger: 'blur' }],
  deptCode: [
    { required: true, message: '请输入科室编码', trigger: 'blur' },
    {
      pattern: /^[A-Za-z0-9_-]+$/,
      message: '编码只能包含字母、数字、下划线和短横线',
      trigger: 'blur'
    }
  ]
}

async function loadData() {
  loading.value = true
  try {
    depts.value = await listAdminDepts(keyword.value || null)
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  keyword.value = ''
  loadData()
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.deptName = row.deptName
  form.deptCode = row.deptCode
  form.description = row.description || ''
  form.status = row.status
  dialogVisible.value = true
}

function resetForm() {
  form.deptName = ''
  form.deptCode = ''
  form.description = ''
  form.status = 1
  formRef.value?.clearValidate()
}

async function submitForm() {
  await formRef.value.validate()
  submitting.value = true
  try {
    if (editingId.value) {
      await updateDept(editingId.value, form)
      ElMessage.success('科室修改成功')
    } else {
      await createDept(form)
      ElMessage.success('科室创建成功')
    }
    dialogVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

async function handleDisable(row) {
  await ElMessageBox.confirm(
    `确认停用科室“${row.deptName}”？停用后不会再出现在挂号选择中。`,
    '停用确认',
    { type: 'warning' }
  )
  await disableDept(row.id)
  ElMessage.success('科室已停用')
  await loadData()
}

onMounted(loadData)
</script>

<style scoped>
.card-title {
  font-weight: 600;
  font-size: 16px;
}
.header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
