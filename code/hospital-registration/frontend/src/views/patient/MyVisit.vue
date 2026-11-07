<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <span class="card-title">我的就诊记录</span>
      </template>

      <el-table :data="records" border stripe v-loading="loading">
        <el-table-column prop="visitTime" label="就诊时间" width="180" />
        <el-table-column prop="doctorName" label="就诊医生" width="150" />
        <el-table-column prop="diagnosis" label="诊断结果" min-width="200" show-overflow-tooltip />
        <el-table-column prop="prescription" label="处方/医嘱" min-width="250" show-overflow-tooltip />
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
import { pageVisit } from '../../api/visit'
import { listDoctors } from '../../api/master'

const records = ref([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const doctors = ref([])

async function loadData() {
  loading.value = true
  try {
    const data = await pageVisit({ pageNum: pageNum.value, pageSize: pageSize.value })
    records.value = data.records.map((r) => ({
      ...r,
      doctorName: doctors.value.find((d) => d.id === r.doctorId)?.realName || `医生${r.doctorId}`
    }))
    total.value = data.total
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  doctors.value = await listDoctors()
  loadData()
})
</script>

<style scoped>
.card-title {
  font-weight: 600;
  font-size: 16px;
}
</style>
