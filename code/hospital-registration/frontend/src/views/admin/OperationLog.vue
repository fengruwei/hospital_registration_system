<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <span class="card-title">操作日志查询</span>
      </template>

      <div class="toolbar log-toolbar">
        <el-input
          v-model="operator"
          clearable
          placeholder="操作人账号或 ID"
          style="width: 190px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select
          v-model="module"
          clearable
          placeholder="全部模块"
          style="width: 150px"
          @change="handleSearch"
        >
          <el-option v-for="item in modules" :key="item" :label="item" :value="item" />
        </el-select>
        <el-select
          v-model="success"
          clearable
          placeholder="全部结果"
          style="width: 130px"
          @change="handleSearch"
        >
          <el-option label="成功" :value="true" />
          <el-option label="失败" :value="false" />
        </el-select>
        <el-date-picker
          v-model="timeRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          value-format="YYYY-MM-DD HH:mm:ss"
          style="width: 360px"
          @change="handleSearch"
        />
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </div>

      <el-table :data="logs" border stripe v-loading="loading">
        <el-table-column label="操作时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="120" />
        <el-table-column prop="roleCodes" label="角色" width="110" />
        <el-table-column prop="module" label="模块" width="110" />
        <el-table-column prop="action" label="操作" width="140" />
        <el-table-column prop="requestUri" label="请求地址" min-width="210" show-overflow-tooltip />
        <el-table-column label="结果" width="90">
          <template #default="{ row }">
            <el-tag :type="row.success ? 'success' : 'danger'">
              {{ row.success ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="durationMs" label="耗时(ms)" width="100" />
        <el-table-column prop="ip" label="IP" width="130" show-overflow-tooltip />
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openDetail(row)">详情</el-button>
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

    <el-drawer v-model="detailVisible" title="操作日志详情" size="min(520px, 92vw)">
      <el-descriptions v-if="currentLog" :column="1" border>
        <el-descriptions-item label="操作人">
          {{ currentLog.operatorName || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="用户 ID">
          {{ currentLog.operatorId ?? '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="角色">{{ currentLog.roleCodes || '-' }}</el-descriptions-item>
        <el-descriptions-item label="模块">{{ currentLog.module }}</el-descriptions-item>
        <el-descriptions-item label="操作">{{ currentLog.action }}</el-descriptions-item>
        <el-descriptions-item label="请求">
          {{ currentLog.httpMethod }} {{ currentLog.requestUri }}
        </el-descriptions-item>
        <el-descriptions-item label="结果">
          {{ currentLog.success ? '成功' : '失败' }}
        </el-descriptions-item>
        <el-descriptions-item label="耗时">
          {{ currentLog.durationMs }} ms
        </el-descriptions-item>
        <el-descriptions-item label="IP">{{ currentLog.ip || '-' }}</el-descriptions-item>
        <el-descriptions-item label="时间">
          {{ formatDateTime(currentLog.createTime) }}
        </el-descriptions-item>
        <el-descriptions-item label="失败原因">
          {{ currentLog.errorMessage || '-' }}
        </el-descriptions-item>
      </el-descriptions>
      <div v-if="currentLog" class="params-block">
        <div class="params-title">请求参数</div>
        <pre>{{ currentLog.requestParams || '-' }}</pre>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { listOperationLogs } from '../../api/admin'

const modules = [
  '个人信息',
  '科室管理',
  '医生管理',
  '排班管理',
  '公告管理',
  '系统配置',
  '接诊'
]

const logs = ref([])
const loading = ref(false)
const operator = ref('')
const module = ref('')
const success = ref()
const timeRange = ref([])
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)

const detailVisible = ref(false)
const currentLog = ref(null)

async function loadData() {
  loading.value = true
  try {
    const data = await listOperationLogs({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      operator: operator.value || null,
      module: module.value || null,
      success: success.value ?? null,
      startTime: timeRange.value?.[0] || null,
      endTime: timeRange.value?.[1] || null
    })
    logs.value = data.records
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
  operator.value = ''
  module.value = ''
  success.value = undefined
  timeRange.value = []
  pageNum.value = 1
  loadData()
}

function openDetail(row) {
  currentLog.value = row
  detailVisible.value = true
}

function formatDateTime(value) {
  return value ? value.replace('T', ' ').slice(0, 19) : ''
}

onMounted(loadData)
</script>

<style scoped>
.card-title {
  font-weight: 600;
  font-size: 16px;
}
.log-toolbar {
  align-items: center;
}
.params-block {
  margin-top: 18px;
}
.params-title {
  margin-bottom: 8px;
  font-weight: 600;
}
pre {
  margin: 0;
  padding: 12px;
  overflow: auto;
  white-space: pre-wrap;
  word-break: break-all;
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-radius: 4px;
}
</style>
