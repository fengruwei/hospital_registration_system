<template>
  <div class="page-card">
    <!-- 顶部指标卡 -->
    <el-row :gutter="16">
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="metric">
            <div class="metric-label">挂号总量</div>
            <div class="metric-value">{{ noShowStat.total }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="metric">
            <div class="metric-label">挂号收入(元)</div>
            <div class="metric-value">¥{{ income }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="metric">
            <div class="metric-label">爽约量</div>
            <div class="metric-value danger">{{ noShowStat.noShow }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="metric">
            <div class="metric-label">爽约率</div>
            <div class="metric-value">{{ (noShowStat.rate * 100).toFixed(1) }}%</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 日期筛选 -->
    <div class="toolbar" style="margin-top: 16px">
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        value-format="YYYY-MM-DD"
        style="width: 300px"
        @change="loadData"
      />
    </div>

    <!-- 图表 -->
    <el-row :gutter="16" style="margin-top: 8px">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><span>科室挂号量</span></template>
          <div ref="deptChartRef" style="height: 320px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><span>医生接诊工作量</span></template>
          <div ref="doctorChartRef" style="height: 320px"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import { dashboard } from '../../api/statistics'

const deptChartRef = ref()
const doctorChartRef = ref()
const dateRange = ref([new Date(Date.now() - 7 * 86400000).toISOString().slice(0, 10), new Date().toISOString().slice(0, 10)])

const noShowStat = ref({ total: 0, noShow: 0, rate: 0 })
const income = ref(0)
const deptStats = ref([])
const doctorStats = ref([])

let deptChart = null
let doctorChart = null

async function loadData() {
  const [start, end] = dateRange.value
  const data = await dashboard(start, end)
  noShowStat.value = data.noShowStat
  income.value = data.income
  deptStats.value = data.deptStats
  doctorStats.value = data.doctorStats
  nextTick(() => {
    renderCharts()
  })
}

function renderCharts() {
  // 科室挂号量（柱状图）
  if (!deptChart) deptChart = echarts.init(deptChartRef.value)
  deptChart.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: deptStats.value.map((d) => d.name) },
    yAxis: { type: 'value' },
    series: [{ type: 'bar', data: deptStats.value.map((d) => d.value), itemStyle: { color: '#409eff' } }]
  })

  // 医生接诊工作量（柱状图）
  if (!doctorChart) doctorChart = echarts.init(doctorChartRef.value)
  doctorChart.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: doctorStats.value.map((d) => d.name) },
    yAxis: { type: 'value' },
    series: [{ type: 'bar', data: doctorStats.value.map((d) => d.value), itemStyle: { color: '#67c23a' } }]
  })
}

function handleResize() {
  deptChart?.resize()
  doctorChart?.resize()
}

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  deptChart?.dispose()
  doctorChart?.dispose()
})
</script>

<style scoped>
.metric {
  text-align: center;
}
.metric-label {
  font-size: 14px;
  color: #999;
}
.metric-value {
  font-size: 28px;
  font-weight: bold;
  margin-top: 8px;
  color: #333;
}
.metric-value.danger {
  color: #f56c6c;
}
</style>
