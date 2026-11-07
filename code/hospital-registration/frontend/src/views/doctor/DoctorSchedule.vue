<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <span class="card-title">我的排班</span>
      </template>

      <div class="toolbar">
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
        <el-table-column label="时段" width="100">
          <template #default="{ row }">{{ row.period === 0 ? '上午' : '下午' }}</template>
        </el-table-column>
        <el-table-column prop="totalNum" label="总号源" width="100" />
        <el-table-column prop="regFee" label="挂号费(元)" width="120" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'success' : 'danger'">
              {{ row.status === 0 ? '正常' : row.status === 1 ? '停诊' : '已结束' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="doctorName" label="出诊医生" width="120" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { listSchedule } from '../../api/schedule'
import { listDoctors, listDepts } from '../../api/master'
import { useUserStore } from '../../store/user'

const userStore = useUserStore()
const schedules = ref([])
const loading = ref(false)
const workDate = ref(new Date().toISOString().slice(0, 10))

async function loadData() {
  loading.value = true
  try {
    // 找到当前医生对应的科室（简化：遍历所有科室的排班）
    // 实际医生通常属于一个科室，这里用医生 ID 匹配
    const depts = await listDepts()
    const doctors = await listDoctors()
    const me = doctors.find((d) => d.userId === userStore.userInfo?.userId)
    if (!me) {
      schedules.value = []
      return
    }
    const myDeptId = me.deptId
    const list = await listSchedule(myDeptId, workDate.value)
    schedules.value = list
      .filter((s) => s.doctorId === me.id)
      .map((s) => ({
        ...s,
        doctorName: me.realName || `医生${s.doctorId}`
      }))
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.card-title {
  font-weight: 600;
  font-size: 16px;
}
</style>
