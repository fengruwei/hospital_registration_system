<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <span class="card-title">接诊（我的患者）</span>
      </template>

      <div class="toolbar">
        <el-radio-group v-model="status" @change="loadData">
          <el-radio-button :value="1">待就诊</el-radio-button>
          <el-radio-button :value="2">已报到</el-radio-button>
          <el-radio-button :value="3">已完成</el-radio-button>
        </el-radio-group>
      </div>

      <el-table :data="records" border stripe v-loading="loading">
        <el-table-column prop="orderNo" label="订单号" width="200" />
        <el-table-column prop="patientName" label="患者" width="120" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="挂号时间" width="180" />
        <el-table-column label="操作" width="250">
          <template #default="{ row }">
            <el-button v-if="row.status === 1" type="success" size="small" @click="handleCheckIn(row)">
              报到
            </el-button>
            <el-button v-if="row.status === 2" type="primary" size="small" @click="openRecord(row)">
              就诊登记
            </el-button>
            <el-button v-if="row.status === 2" type="success" size="small" @click="handleComplete(row)">
              完成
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
    </el-card>

    <!-- 就诊登记弹窗 -->
    <el-dialog v-model="dialogVisible" title="就诊登记" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="诊断结果" prop="diagnosis">
          <el-input v-model="form.diagnosis" type="textarea" :rows="3" placeholder="请输入诊断结果" />
        </el-form-item>
        <el-form-item label="处方/医嘱" prop="prescription">
          <el-input v-model="form.prescription" type="textarea" :rows="3" placeholder="请输入处方或医嘱" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitRecord">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { pageRegistration, completeRegistration, checkIn } from '../../api/registration'
import { recordVisit } from '../../api/visit'
import { useUserStore } from '../../store/user'

const userStore = useUserStore()
const records = ref([])
const loading = ref(false)
const status = ref(1)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref()
const currentReg = ref(null)

const form = reactive({ diagnosis: '', prescription: '' })
const rules = {
  diagnosis: [{ required: true, message: '请输入诊断结果', trigger: 'blur' }]
}

const statusTextMap = { 0: '待支付', 1: '待就诊', 2: '已报到', 3: '已完成', 4: '已取消', 5: '停诊取消', 6: '爽约' }
const statusTypeMap = { 0: 'warning', 1: 'primary', 2: 'info', 3: 'success', 4: 'danger', 5: 'danger', 6: 'danger' }

function statusText(s) { return statusTextMap[s] || '未知' }
function statusType(s) { return statusTypeMap[s] || 'info' }

async function loadData() {
  loading.value = true
  try {
    const data = await pageRegistration({ pageNum: pageNum.value, pageSize: pageSize.value, status: status.value })
    // 行级隔离已保证只返回当前医生的挂号
    records.value = data.records.map((r) => ({ ...r, patientName: `患者${r.userId}` }))
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function openRecord(row) {
  currentReg.value = row
  form.diagnosis = ''
  form.prescription = ''
  dialogVisible.value = true
}

async function submitRecord() {
  await formRef.value.validate()
  submitting.value = true
  try {
    await recordVisit({
      registrationId: currentReg.value.id,
      patientId: currentReg.value.userId,
      doctorId: currentReg.value.doctorId,
      diagnosis: form.diagnosis,
      prescription: form.prescription
    })
    ElMessage.success('就诊登记成功')
    dialogVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function handleComplete(row) {
  await completeRegistration(row.id)
  ElMessage.success('就诊完成')
  loadData()
}

async function handleCheckIn(row) {
  await checkIn(row.id)
  ElMessage.success('报到成功')
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.card-title {
  font-weight: 600;
  font-size: 16px;
}
</style>
