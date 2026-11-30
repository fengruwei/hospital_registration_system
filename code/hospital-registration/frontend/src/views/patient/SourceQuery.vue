<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <span class="card-title">挂号大厅</span>
      </template>

      <!-- 查询条件 -->
      <div class="toolbar">
        <el-select v-model="deptId" placeholder="选择科室" style="width: 200px" @change="loadDoctors">
          <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
        </el-select>
        <el-select v-model="doctorId" placeholder="选择医生（可选）" clearable style="width: 200px">
          <el-option v-for="doc in doctors" :key="doc.id" :label="`${doc.title || ''} ${doc.realName || ''}`" :value="doc.id" />
        </el-select>
        <el-date-picker
          v-model="workDate"
          type="date"
          placeholder="选择日期"
          value-format="YYYY-MM-DD"
          :disabled-date="disablePastDate"
          style="width: 180px"
        />
        <el-button type="primary" @click="loadSchedule">查询排班</el-button>
      </div>

      <!-- 排班列表 -->
      <el-table :data="schedules" border stripe v-loading="loading">
        <el-table-column prop="workDate" label="日期" width="120" />
        <el-table-column label="时段" width="100">
          <template #default="{ row }">{{ row.period === 0 ? '上午' : '下午' }}</template>
        </el-table-column>
        <el-table-column prop="doctorName" label="医生" width="120" />
        <el-table-column prop="deptName" label="科室" width="120" />
        <el-table-column prop="regFee" label="挂号费(元)" width="120" />
        <el-table-column label="余号" width="100">
          <template #default="{ row }">
            <el-tag :type="row.availableNum > 0 ? 'success' : 'danger'">
              {{ row.availableNum }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作">
          <template #default="{ row }">
            <el-button
              type="primary"
              size="small"
              :disabled="row.availableNum <= 0"
              @click="handleRegister(row)"
            >
              挂号
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && schedules.length === 0" description="请选择科室和日期查询排班" />
    </el-card>

    <!-- 挂号确认弹窗 -->
    <el-dialog v-model="dialogVisible" title="确认挂号" width="420px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="科室">{{ current.deptName }}</el-descriptions-item>
        <el-descriptions-item label="医生">{{ current.doctorName }}</el-descriptions-item>
        <el-descriptions-item label="日期">{{ current.workDate }}</el-descriptions-item>
        <el-descriptions-item label="时段">{{ current.period === 0 ? '上午' : '下午' }}</el-descriptions-item>
        <el-descriptions-item label="挂号费">{{ current.regFee }} 元</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="confirmRegister">确认挂号</el-button>
      </template>
    </el-dialog>

    <!-- 挂号结果弹窗 -->
    <el-dialog v-model="resultVisible" title="挂号成功" width="420px">
      <el-result icon="success" title="挂号成功，请尽快支付" :sub-title="`订单号：${resultOrderNo}`">
        <template #extra>
          <el-button type="primary" :loading="paying" @click="handlePay">立即支付</el-button>
          <el-button @click="resultVisible = false">稍后支付</el-button>
        </template>
      </el-result>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listDepts, listDoctors } from '../../api/master'
import { getScheduleAvailability, listSchedule } from '../../api/schedule'
import { createRegistration, pay } from '../../api/registration'

const depts = ref([])
const doctors = ref([])
const schedules = ref([])
const loading = ref(false)
const deptId = ref()
const doctorId = ref()
const workDate = ref(new Date(Date.now() + 86400000).toISOString().slice(0, 10))

const dialogVisible = ref(false)
const resultVisible = ref(false)
const submitting = ref(false)
const current = reactive({})
const resultOrderNo = ref('')
const paying = ref(false)
const router = useRouter()

function disablePastDate(date) {
  return date.getTime() < Date.now() - 86400000
}

async function loadDepts() {
  depts.value = await listDepts()
}

async function loadDoctors() {
  doctors.value = await listDoctors(deptId.value)
}

async function loadSchedule() {
  if (!deptId.value) {
    ElMessage.warning('请先选择科室')
    return
  }
  loading.value = true
  try {
    const list = await listSchedule(deptId.value, workDate.value)
    const availability = await Promise.all(
      list.map((schedule) => getScheduleAvailability(schedule.id))
    )
    const availabilityMap = new Map(
      availability.map((item) => [item.scheduleId, item.availableNum])
    )
    // 关联医生/科室名称
    schedules.value = list.map((s) => ({
      ...s,
      doctorName: doctors.value.find((d) => d.id === s.doctorId)?.realName || `医生${s.doctorId}`,
      deptName: depts.value.find((d) => d.id === s.deptId)?.deptName || '',
      availableNum: availabilityMap.get(s.id) ?? 0
    }))
  } finally {
    loading.value = false
  }
}

function handleRegister(row) {
  Object.assign(current, row)
  dialogVisible.value = true
}

async function confirmRegister() {
  submitting.value = true
  try {
    const data = await createRegistration({ scheduleId: current.id })
    resultOrderNo.value = data.orderNo
    dialogVisible.value = false
    resultVisible.value = true
  } finally {
    submitting.value = false
  }
}

async function handlePay() {
  if (!resultOrderNo.value) return
  paying.value = true
  try {
    await pay(resultOrderNo.value)
    ElMessage.success('支付成功')
    resultVisible.value = false
    await router.push('/my-registration')
  } finally {
    paying.value = false
  }
}

onMounted(() => {
  loadDepts()
})
</script>

<style scoped>
.card-title {
  font-weight: 600;
  font-size: 16px;
}
</style>
