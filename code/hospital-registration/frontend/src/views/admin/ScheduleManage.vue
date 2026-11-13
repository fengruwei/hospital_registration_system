<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <div class="header-row">
          <span class="card-title">排班管理</span>
          <el-button type="primary" size="small" @click="openPublish">发布排班</el-button>
        </div>
      </template>

      <div class="toolbar">
        <el-select
          v-model="deptId"
          placeholder="全部科室"
          clearable
          style="width: 180px"
          @change="handleSearch"
        >
          <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
        </el-select>
        <el-date-picker
          v-model="workDate"
          type="date"
          placeholder="全部日期"
          clearable
          value-format="YYYY-MM-DD"
          style="width: 180px"
          @change="handleSearch"
        />
        <el-select
          v-model="status"
          placeholder="全部状态"
          clearable
          style="width: 150px"
          @change="handleSearch"
        >
          <el-option :value="0" label="正常" />
          <el-option :value="1" label="停诊" />
          <el-option :value="2" label="已结束" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </div>

      <el-table :data="schedules" border stripe v-loading="loading">
        <el-table-column prop="workDate" label="日期" width="130" />
        <el-table-column label="时段" width="90">
          <template #default="{ row }">{{ row.period === 0 ? '上午' : '下午' }}</template>
        </el-table-column>
        <el-table-column prop="deptName" label="科室" width="120" />
        <el-table-column prop="doctorName" label="医生" width="120" />
        <el-table-column prop="totalNum" label="号源数" width="90" />
        <el-table-column prop="regFee" label="挂号费(元)" width="110" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'success' : row.status === 1 ? 'warning' : 'info'">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" type="primary" link @click="openEdit(row)">
              编辑
            </el-button>
            <el-button v-if="row.status === 0" type="danger" size="small" @click="handleStop(row)">
              停诊
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        style="margin-top: 16px; justify-content: flex-end"
        @current-change="loadData"
      />
      <el-empty v-if="!loading && schedules.length === 0" description="暂无排班" />
    </el-card>

    <!-- 发布排班弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="min(480px, 92vw)" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="科室" prop="deptId">
          <el-select v-model="form.deptId" placeholder="选择科室" style="width: 100%" @change="loadDoctors">
            <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="医生" prop="doctorId">
          <el-select v-model="form.doctorId" placeholder="选择医生" style="width: 100%">
            <el-option
              v-for="doc in doctors"
              :key="doc.id"
              :label="`${doc.title || ''} ${doc.realName || ''}`"
              :value="doc.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="日期" prop="workDate">
          <el-date-picker v-model="form.workDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="时段" prop="period">
          <el-radio-group v-model="form.period">
            <el-radio :value="0">上午</el-radio>
            <el-radio :value="1">下午</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="号源数" prop="totalNum">
          <el-input-number v-model="form.totalNum" :min="1" :max="100" />
        </el-form-item>
        <el-form-item label="挂号费" prop="regFee">
          <el-input-number v-model="form.regFee" :min="0" :precision="2" :step="1" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitPublish">
          {{ editingId ? '保存' : '发布' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listDepts, listDoctors } from '../../api/master'
import {
  listAdminSchedules,
  publishSchedule,
  stopSchedule,
  updateSchedule
} from '../../api/schedule'
import { listSystemConfigs } from '../../api/admin'

const depts = ref([])
const doctors = ref([])
const schedules = ref([])
const loading = ref(false)
const deptId = ref()
const workDate = ref('')
const status = ref()
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref()
const editingId = ref(null)
const defaultTotalNum = ref(20)
const defaultRegFee = ref(20)
const dialogTitle = computed(() => editingId.value ? '修改排班' : '发布排班')

const form = reactive({
  deptId: null,
  doctorId: null,
  workDate: '',
  period: 0,
  totalNum: 20,
  regFee: 20
})

const rules = {
  deptId: [{ required: true, message: '请选择科室', trigger: 'change' }],
  doctorId: [{ required: true, message: '请选择医生', trigger: 'change' }],
  workDate: [{ required: true, message: '请选择日期', trigger: 'change' }]
}

function statusText(value) {
  return value === 0 ? '正常' : value === 1 ? '停诊' : '已结束'
}

async function loadDepts() {
  depts.value = await listDepts()
}

async function loadDoctors() {
  doctors.value = await listDoctors(form.deptId)
}

async function loadData() {
  loading.value = true
  try {
    const data = await listAdminSchedules({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      deptId: deptId.value || null,
      workDate: workDate.value || null,
      status: status.value ?? null
    })
    schedules.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pageNum.value = 1
  loadData()
}

function resetQuery() {
  deptId.value = undefined
  workDate.value = ''
  status.value = undefined
  pageNum.value = 1
  loadData()
}

function openPublish() {
  editingId.value = null
  form.deptId = deptId.value || null
  form.doctorId = null
  form.workDate = workDate.value || new Date(Date.now() + 86400000).toISOString().slice(0, 10)
  form.period = 0
  form.totalNum = defaultTotalNum.value
  form.regFee = defaultRegFee.value
  dialogVisible.value = true
  loadDoctors()
}

function openEdit(row) {
  editingId.value = row.id
  form.deptId = row.deptId
  form.doctorId = row.doctorId
  form.workDate = row.workDate
  form.period = row.period
  form.totalNum = row.totalNum
  form.regFee = Number(row.regFee)
  dialogVisible.value = true
  loadDoctors()
}

async function submitPublish() {
  await formRef.value.validate()
  submitting.value = true
  try {
    if (editingId.value) {
      await updateSchedule(editingId.value, {
        deptId: form.deptId,
        doctorId: form.doctorId,
        workDate: form.workDate,
        period: form.period,
        totalNum: form.totalNum,
        regFee: form.regFee
      })
      ElMessage.success('排班修改成功')
    } else {
      await publishSchedule(form)
      ElMessage.success('排班发布成功')
    }
    dialogVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

function resetForm() {
  editingId.value = null
  formRef.value?.clearValidate()
}

async function handleStop(row) {
  await ElMessageBox.confirm('确认停诊该排班？', '停诊确认', { type: 'warning' })
  await stopSchedule(row.id)
  ElMessage.success('已停诊')
  await loadData()
}

onMounted(async () => {
  await loadDepts()
  await loadConfigDefaults()
  await loadData()
})

async function loadConfigDefaults() {
  const data = await listSystemConfigs({ pageNum: 1, pageSize: 100 })
  const totalConfig = data.records.find((item) => item.configKey === 'schedule.default-total-num')
  const feeConfig = data.records.find((item) => item.configKey === 'schedule.default-reg-fee')
  if (totalConfig) {
    defaultTotalNum.value = Number(totalConfig.configValue)
  }
  if (feeConfig) {
    defaultRegFee.value = Number(feeConfig.configValue)
  }
}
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
