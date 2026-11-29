<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <div class="header-row">
          <span class="card-title">公告管理</span>
          <el-button type="primary" size="small" @click="openCreate">新增公告</el-button>
        </div>
      </template>

      <el-table :data="campaigns" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="标题" width="180" show-overflow-tooltip />
        <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip />
        <el-table-column label="目标" width="150">
          <template #default="{ row }">
            {{ targetText(row) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="publishTime" label="发布时间" width="180" />
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" type="primary" link @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.status === 0" type="success" link @click="handlePublish(row)">发布</el-button>
            <el-button v-if="row.status === 1" type="danger" link @click="handleWithdraw(row)">撤回</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && campaigns.length === 0" description="暂无公告" />
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑公告' : '新增公告'"
      width="620px"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="公告标题" prop="title">
          <el-input v-model="form.title" maxlength="100" placeholder="请输入公告标题" />
        </el-form-item>
        <el-form-item label="公告内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="5"
            maxlength="5000"
            show-word-limit
            placeholder="请输入公告内容"
          />
        </el-form-item>
        <el-form-item label="发送目标" prop="targetType">
          <el-radio-group v-model="form.targetType">
            <el-radio :value="0">全部患者</el-radio>
            <el-radio :value="1">指定患者</el-radio>
            <el-radio :value="2">全部医生</el-radio>
            <el-radio :value="3">指定医生</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.targetType === 1 || form.targetType === 3" label="指定接收人" prop="targetUserId">
          <el-select
            v-model="form.targetUserId"
            filterable
            :placeholder="form.targetType === 1 ? '请选择患者' : '请选择医生'"
            style="width: 100%"
          >
            <el-option
              v-for="recipient in form.targetType === 1 ? patients : doctors"
              :key="recipient.id"
              :label="`${recipient.realName || recipient.username}（${recipient.username}）`"
              :value="recipient.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存草稿</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listAdminMessages,
  listMessagePatients,
  listMessageDoctors,
  createMessageCampaign,
  updateMessageCampaign,
  publishMessageCampaign,
  withdrawMessageCampaign
} from '../../api/admin'

const campaigns = ref([])
const patients = ref([])
const doctors = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref(null)
const formRef = ref()

const form = reactive({
  title: '',
  content: '',
  targetType: 0,
  targetUserId: null
})

const rules = {
  title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入公告内容', trigger: 'blur' }],
  targetType: [{ required: true, message: '请选择发送目标', trigger: 'change' }]
}

function statusText(status) {
  return status === 0 ? '草稿' : status === 1 ? '已发布' : '已撤回'
}

function statusTag(status) {
  return status === 0 ? 'info' : status === 1 ? 'success' : 'danger'
}

function targetText(row) {
  const targetLabels = { 0: '全部患者', 2: '全部医生' }
  if (targetLabels[row.targetType]) return targetLabels[row.targetType]
  const entity = row.targetType === 1 ? '患者' : '医生'
  return row.targetName || `${entity}${row.targetUserId}`
}

async function loadData() {
  loading.value = true
  try {
    campaigns.value = await listAdminMessages()
  } finally {
    loading.value = false
  }
}

async function loadPatients() {
  patients.value = await listMessagePatients()
}

async function loadDoctors() {
  doctors.value = await listMessageDoctors()
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.title = row.title
  form.content = row.content
  form.targetType = row.targetType
  form.targetUserId = row.targetUserId
  dialogVisible.value = true
}

function resetForm() {
  form.title = ''
  form.content = ''
  form.targetType = 0
  form.targetUserId = null
  formRef.value?.clearValidate()
}

async function submitForm() {
  await formRef.value.validate()
  if ((form.targetType === 1 || form.targetType === 3) && !form.targetUserId) {
    ElMessage.warning(form.targetType === 1 ? '请选择指定患者' : '请选择指定医生')
    return
  }
  submitting.value = true
  try {
    const payload = {
      title: form.title,
      content: form.content,
      targetType: form.targetType,
      targetUserId: form.targetType === 1 || form.targetType === 3 ? form.targetUserId : null
    }
    if (editingId.value) {
      await updateMessageCampaign(editingId.value, payload)
      ElMessage.success('公告草稿已更新')
    } else {
      await createMessageCampaign(payload)
      ElMessage.success('公告草稿已创建')
    }
    dialogVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

async function handlePublish(row) {
  await ElMessageBox.confirm(
    `确认发布公告“${row.title}”？发布后将不能直接编辑。`,
    '发布确认',
    { type: 'warning' }
  )
  await publishMessageCampaign(row.id)
  ElMessage.success('公告已发布')
  await loadData()
}

async function handleWithdraw(row) {
  await ElMessageBox.confirm(
    `确认撤回公告“${row.title}”？已发送的站内信会从收件箱移除。`,
    '撤回确认',
    { type: 'warning' }
  )
  await withdrawMessageCampaign(row.id)
  ElMessage.success('公告已撤回')
  await loadData()
}

onMounted(async () => {
  await loadPatients()
  await loadDoctors()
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
