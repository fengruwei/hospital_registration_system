<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <span class="card-title">消息通知</span>
      </template>

      <el-table :data="records" border stripe v-loading="loading">
        <el-table-column label="类型" width="120">
          <template #default="{ row }">
            <el-tag :type="bizTypeTag(row.bizType)">{{ bizTypeText(row.bizType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" width="220" />
        <el-table-column prop="content" label="内容" min-width="280" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.readFlag === 1 ? 'info' : 'danger'" size="small">
              {{ row.readFlag === 1 ? '已读' : '未读' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="时间" width="180" />
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button v-if="row.readFlag === 0" size="small" @click="handleRead(row)">标为已读</el-button>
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
import { ElMessage } from 'element-plus'
import { pageMessage, markRead } from '../../api/message'

const records = ref([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)

const bizTypeMap = {
  0: '就诊提醒', 1: '停诊通知', 2: '支付通知', 3: '系统通知', 4: '支付失败通知',
  5: '支付超时通知', 6: '退款通知'
}
const bizTypeTagMap = {
  0: 'primary', 1: 'warning', 2: 'success', 3: 'info', 4: 'danger', 5: 'warning', 6: 'info'
}

function bizTypeText(t) {
  return bizTypeMap[t] || '通知'
}
function bizTypeTag(t) {
  return bizTypeTagMap[t] || 'info'
}

async function loadData() {
  loading.value = true
  try {
    const data = await pageMessage({ pageNum: pageNum.value, pageSize: pageSize.value })
    records.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function handleRead(row) {
  await markRead(row.id)
  ElMessage.success('已标记为已读')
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
