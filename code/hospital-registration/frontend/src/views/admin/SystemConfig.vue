<template>
  <div class="page-card">
    <el-card shadow="never">
      <template #header>
        <span class="card-title">系统参数配置</span>
      </template>

      <div class="toolbar">
        <el-input
          v-model="keyword"
          clearable
          placeholder="参数名称或参数键"
          style="width: 260px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </div>

      <el-table :data="configs" border stripe v-loading="loading">
        <el-table-column prop="configName" label="参数名称" width="180" />
        <el-table-column prop="configKey" label="参数键" min-width="230" />
        <el-table-column prop="configValue" label="参数值" width="150" />
        <el-table-column prop="valueType" label="类型" width="110" />
        <el-table-column prop="description" label="说明" min-width="240" />
        <el-table-column label="更新时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.updateTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEdit(row)">修改</el-button>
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

    <el-dialog v-model="dialogVisible" title="修改系统参数" width="min(500px, 92vw)">
      <el-form label-width="90px">
        <el-form-item label="参数名称">
          <el-input :model-value="editing?.configName" disabled />
        </el-form-item>
        <el-form-item label="参数键">
          <el-input :model-value="editing?.configKey" disabled />
        </el-form-item>
        <el-form-item label="参数值">
          <el-input
            v-if="editing?.valueType === 'STRING'"
            v-model="stringValue"
            maxlength="255"
          />
          <el-input-number
            v-else-if="editing?.valueType === 'INTEGER'"
            v-model="numericValue"
            :min="0"
            :step="1"
            :precision="0"
            style="width: 100%"
          />
          <el-input-number
            v-else-if="editing?.valueType === 'DECIMAL'"
            v-model="numericValue"
            :min="0"
            :precision="2"
            style="width: 100%"
          />
          <el-switch
            v-else-if="editing?.valueType === 'BOOLEAN'"
            v-model="booleanValue"
          />
        </el-form-item>
        <el-form-item label="说明">
          <span class="description">{{ editing?.description }}</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listSystemConfigs, updateSystemConfig } from '../../api/admin'

const configs = ref([])
const loading = ref(false)
const keyword = ref('')
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)

const dialogVisible = ref(false)
const submitting = ref(false)
const editing = ref(null)
const stringValue = ref('')
const numericValue = ref(0)
const booleanValue = ref(false)

async function loadData() {
  loading.value = true
  try {
    const data = await listSystemConfigs({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      keyword: keyword.value || null
    })
    configs.value = data.records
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
  keyword.value = ''
  pageNum.value = 1
  loadData()
}

function openEdit(row) {
  editing.value = row
  stringValue.value = row.configValue
  numericValue.value = Number(row.configValue)
  booleanValue.value = row.configValue === 'true'
  dialogVisible.value = true
}

function formatDateTime(value) {
  return value ? value.replace('T', ' ').slice(0, 19) : ''
}

async function submitForm() {
  let value = stringValue.value
  if (editing.value.valueType === 'INTEGER') {
    value = String(Math.trunc(numericValue.value))
  } else if (editing.value.valueType === 'DECIMAL') {
    value = Number(numericValue.value).toFixed(2)
  } else if (editing.value.valueType === 'BOOLEAN') {
    value = String(booleanValue.value)
  }
  if (value === null || value === '') {
    ElMessage.warning('参数值不能为空')
    return
  }
  submitting.value = true
  try {
    await updateSystemConfig(editing.value.configKey, { configValue: value })
    ElMessage.success('系统参数修改成功')
    dialogVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.card-title {
  font-weight: 600;
  font-size: 16px;
}
.description {
  color: #606266;
  line-height: 1.6;
}
</style>
