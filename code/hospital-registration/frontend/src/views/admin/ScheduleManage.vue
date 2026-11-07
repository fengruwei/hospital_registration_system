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
        <el-select v-model="deptId" placeholder="选择科室" style="width: 180px" @change="loadData">
          <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
        </el-select>
        <el-date-picker
          v-model="workDate"
          type="date"
          placeholder="选择日期"
          value-format="YYYY-MM-DD"
          style="width: 180px"
          @change="loadData"
        />
      </div>

      <el-table :data="schedules" border stripe v-loading="loading">
        <el-table-column prop="workDate" label="日期" width="140" />
        <el-table-column label="时段" width="90">
          <template #default="{ row }">{{ row.period === 0 ? '上午' : '下午' }}</template>
        </el-table-column>
        <el-table-column prop="doctorName" label="医生" width="120" />
        <el-table-column prop="totalNum" label="号源数" width="90" />
        <el-table-column prop="regFee" label="挂号费(元)" width="110" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'success' : 'danger'">
              {{ row.status === 0 ? '正常' : row.status === 1 ? '停诊' : '已结束' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" type="danger" size="small" @click="handleStop(row)">
              停诊
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && schedules.length === 0" description="请选择科室和日期" />
    </el-card>

    <!-- 发布排班弹窗 -->
    <el-dialog v-model="dialogVisible" title="发布排班" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="科室" prop="deptId">
          <el-select v-model="form.deptId" placeholder="选择科室" style="width: 100%" @change="loadDoctors">
            <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="医生" prop="doctorId">
          <el-select v-model="form.doctorId" placeholder="选择医生" style="width: 100%">
            <el-option v-for="doc in doctors" :key="doc.id" :label="`${doc.title || ''} ${doc.realName || ''}`" :value="doc.id" />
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
        <el-button type="primary" :loading="submitting" @click="submitPublish">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listDepts, listDoctors } from '../../api/master'
import { listSchedule, publishSchedule, stopSchedule } from '../../api/schedule'

const depts = ref([])
const doctors = ref([])
const schedules = ref([])
const loading = ref(false)
const deptId = ref()
const workDate = ref(new Date(Date.now() + 86400000).toISOString().slice(0, 10))

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref()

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

async function loadDepts() {
  depts.value = await listDepts()
}

async function loadDoctors() {
  doctors.value = await listDoctors(form.deptId)
}

async function loadData() {
  if (!deptId.value) return
  loading.value = true
  try {
    const list = await listSchedule(deptId.value, workDate.value)
    const allDoctors = await listDoctors(deptId.value)
    schedules.value = list.map((s) => ({
      ...s,
      doctorName: allDoctors.find((d) => d.id === s.doctorId)?.realName || `医生${s.doctorId}`
    }))
  } finally {
    loading.value = false
  }
}

function openPublish() {
  form.deptId = deptId.value || null
  form.doctorId = null
  form.workDate = workDate.value
  form.period = 0
  form.totalNum = 20
  form.regFee = 20
  dialogVisible.value = true
  loadDoctors()
}

async function submitPublish() {
  await formRef.value.validate()
  submitting.value = true
  try {
    await publishSchedule(form)
    ElMessage.success('排班发布成功')
    dialogVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function handleStop(row) {
  await ElMessageBox.confirm('确认停诊该排班？', '停诊确认', { type: 'warning' })
  await stopSchedule(row.id)
  ElMessage.success('已停诊')
  loadData()
}

onMounted(loadDepts)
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
