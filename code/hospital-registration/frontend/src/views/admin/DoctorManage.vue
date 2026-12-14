<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <div class="header-row">
          <span class="card-title">医生管理</span>
          <el-button type="primary" size="small" @click="openCreate">新增医生</el-button>
        </div>
      </template>

      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索账号或医生姓名"
          clearable
          style="width: 220px"
          @keyup.enter="loadData"
          @clear="loadData"
        />
        <el-select
          v-model="filterDeptId"
          placeholder="全部科室"
          clearable
          style="width: 180px"
          @change="loadData"
        >
          <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
        </el-select>
        <el-button type="primary" @click="loadData">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </div>

      <el-table :data="doctors" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="登录账号" width="130" />
        <el-table-column prop="realName" label="医生姓名" width="110" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="deptName" label="所属科室" width="120" />
        <el-table-column prop="title" label="职称" width="110" />
        <el-table-column prop="specialty" label="擅长领域" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '在岗' : '停用' }}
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
      <el-empty v-if="!loading && doctors.length === 0" description="暂无医生" />
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑医生' : '新增医生'"
      width="620px"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="登录账号" prop="username">
              <el-input
                v-model="form.username"
                maxlength="50"
                :disabled="!!editingId"
                placeholder="字母、数字、下划线"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="医生姓名" prop="realName">
              <el-input v-model="form.realName" maxlength="50" placeholder="真实姓名" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="登录密码" prop="password">
              <el-input
                v-model="form.password"
                type="password"
                show-password
                maxlength="50"
                :placeholder="editingId ? '留空则不修改' : '至少 6 位'"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="手机号" prop="phone">
              <el-input
                v-model="form.phone"
                maxlength="11"
                :placeholder="editingId ? '留空则不修改' : '11 位手机号'"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="所属科室" prop="deptId">
              <el-select v-model="form.deptId" placeholder="请选择科室" style="width: 100%">
                <el-option
                  v-for="d in formDepts"
                  :key="d.id"
                  :label="d.deptName"
                  :value="d.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="职称" prop="title">
              <el-input v-model="form.title" maxlength="50" placeholder="例如：主任医师" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="擅长领域" prop="specialty">
          <el-input v-model="form.specialty" maxlength="200" placeholder="例如：高血压、糖尿病" />
        </el-form-item>

        <el-form-item label="医生简介" prop="introduction">
          <el-input
            v-model="form.introduction"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="医生简介"
          />
        </el-form-item>

        <el-form-item v-if="editingId" label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">在岗</el-radio>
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listAdminDepts,
  listAdminDoctors,
  createDoctor,
  updateDoctor,
  disableDoctor
} from '../../api/admin'

const doctors = ref([])
const depts = ref([])
const loading = ref(false)
const keyword = ref('')
const filterDeptId = ref()

const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref(null)
const formRef = ref()

const form = reactive({
  username: '',
  password: '',
  realName: '',
  phone: '',
  deptId: null,
  title: '',
  specialty: '',
  introduction: '',
  status: 1
})

const formDepts = computed(() => {
  if (editingId.value) return depts.value
  return depts.value.filter((d) => d.status === 1)
})

const rules = {
  username: [
    { required: true, message: '请输入登录账号', trigger: 'blur' },
    {
      pattern: /^[A-Za-z0-9_]{3,50}$/,
      message: '账号为 3-50 位字母、数字或下划线',
      trigger: 'blur'
    }
  ],
  password: [
    {
      validator: (rule, value, callback) => {
        if (!editingId.value && !value) callback(new Error('请输入初始密码'))
        else if (value && value.length < 6) callback(new Error('密码至少 6 位'))
        else callback()
      },
      trigger: 'blur'
    }
  ],
  realName: [{ required: true, message: '请输入医生姓名', trigger: 'blur' }],
  phone: [
    {
      pattern: /^$|^1\d{10}$/,
      message: '手机号格式不正确',
      trigger: 'blur'
    }
  ],
  deptId: [{ required: true, message: '请选择所属科室', trigger: 'change' }]
}

async function loadDepts() {
  depts.value = await listAdminDepts()
}

async function loadData() {
  loading.value = true
  try {
    doctors.value = await listAdminDoctors({
      deptId: filterDeptId.value || null,
      keyword: keyword.value || null
    })
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  keyword.value = ''
  filterDeptId.value = undefined
  loadData()
}

function openCreate() {
  editingId.value = null
  resetForm()
  form.deptId = formDepts.value[0]?.id || null
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.username = row.username
  form.password = ''
  form.realName = row.realName
  form.phone = ''
  form.deptId = row.deptId
  form.title = row.title || ''
  form.specialty = row.specialty || ''
  form.introduction = row.introduction || ''
  form.status = row.status
  dialogVisible.value = true
}

function resetForm() {
  form.username = ''
  form.password = ''
  form.realName = ''
  form.phone = ''
  form.deptId = null
  form.title = ''
  form.specialty = ''
  form.introduction = ''
  form.status = 1
  formRef.value?.clearValidate()
}

async function submitForm() {
  await formRef.value.validate()
  submitting.value = true
  try {
    if (editingId.value) {
      await updateDoctor(editingId.value, {
        password: form.password || null,
        realName: form.realName,
        phone: form.phone || null,
        deptId: form.deptId,
        title: form.title,
        specialty: form.specialty,
        introduction: form.introduction,
        status: form.status
      })
      ElMessage.success('医生修改成功')
    } else {
      await createDoctor({
        username: form.username,
        password: form.password,
        realName: form.realName,
        phone: form.phone || null,
        deptId: form.deptId,
        title: form.title,
        specialty: form.specialty,
        introduction: form.introduction
      })
      ElMessage.success('医生创建成功')
    }
    dialogVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

async function handleDisable(row) {
  await ElMessageBox.confirm(
    `确认停用医生“${row.realName}”？停用后该医生账号将无法登录。`,
    '停用确认',
    { type: 'warning' }
  )
  await disableDoctor(row.id)
  ElMessage.success('医生已停用')
  await loadData()
}

onMounted(async () => {
  await loadDepts()
  await loadData()
})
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
