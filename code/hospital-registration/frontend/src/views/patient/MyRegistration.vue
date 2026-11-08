<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <span class="card-title">我的挂号</span>
      </template>

      <div class="toolbar">
        <el-radio-group v-model="status" @change="loadData">
          <el-radio-button :value="null">全部</el-radio-button>
          <el-radio-button :value="0">待支付</el-radio-button>
          <el-radio-button :value="1">待就诊</el-radio-button>
          <el-radio-button :value="2">已报到</el-radio-button>
          <el-radio-button :value="3">已完成</el-radio-button>
          <el-radio-button :value="4">已取消</el-radio-button>
        </el-radio-group>
      </div>

      <el-table :data="records" border stripe v-loading="loading">
        <el-table-column prop="orderNo" label="订单号" width="200" />
        <el-table-column prop="doctorName" label="医生" width="120" />
        <el-table-column prop="amount" label="挂号费(元)" width="110" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="220">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 0"
              type="primary"
              size="small"
              :loading="payingId === row.id"
              @click="handlePay(row)"
            >
              支付
            </el-button>
            <el-button v-if="row.status === 1" type="success" size="small" @click="handleCheckIn(row)">报到</el-button>
            <el-button v-if="row.status === 0 || row.status === 1" type="danger" size="small" @click="handleCancel(row)">取消</el-button>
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
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageRegistration, pay, cancelRegistration, checkIn } from '../../api/registration'
import { listDepts, listDoctors } from '../../api/master'

const records = ref([])
const loading = ref(false)
const status = ref(null)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const payingId = ref(null)

const doctors = ref([])
const depts = ref([])

const statusTextMap = {
  0: '待支付', 1: '待就诊', 2: '已报到', 3: '已完成', 4: '已取消', 5: '停诊取消', 6: '爽约'
}
const statusTypeMap = {
  0: 'warning', 1: 'primary', 2: 'info', 3: 'success', 4: 'danger', 5: 'danger', 6: 'danger'
}

function statusText(s) {
  return statusTextMap[s] || '未知'
}
function statusType(s) {
  return statusTypeMap[s] || 'info'
}

async function loadDoctors() {
  const list = await listDoctors()
  doctors.value = list
}

async function loadData() {
  loading.value = true
  try {
    const data = await pageRegistration({ pageNum: pageNum.value, pageSize: pageSize.value, status: status.value })
    records.value = data.records.map((r) => ({
      ...r,
      doctorName: doctors.value.find((d) => d.id === r.doctorId)?.realName || `医生${r.doctorId}`
    }))
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function handlePay(row) {
  await ElMessageBox.confirm('确认支付挂号费？', '支付确认', { type: 'info' })
  payingId.value = row.id
  try {
    await pay(row.orderNo)
    ElMessage.success('支付成功')
    await loadData()
  } finally {
    payingId.value = null
  }
}

async function handleCheckIn(row) {
  await checkIn(row.id)
  ElMessage.success('报到成功')
  loadData()
}

async function handleCancel(row) {
  await ElMessageBox.confirm('确认取消该挂号？', '取消确认', { type: 'warning' })
  await cancelRegistration(row.id)
  ElMessage.success('已取消')
  loadData()
}

onMounted(() => {
  loadDoctors().then(loadData)
})
</script>

<style scoped>
.card-title {
  font-weight: 600;
  font-size: 16px;
}
</style>
