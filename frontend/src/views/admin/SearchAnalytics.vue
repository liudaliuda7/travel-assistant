<template>
  <div>
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="4">
        <el-card shadow="hover">
          <el-statistic :title="$t('admin.search.totalDocs')" :value="stats.totalDocs || 0" />
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover">
          <el-statistic :title="$t('search.filter.scenic')" :value="stats.scenicCount || 0" />
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover">
          <el-statistic :title="$t('search.filter.hotel')" :value="stats.hotelCount || 0" />
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover">
          <el-statistic :title="$t('search.filter.food')" :value="stats.foodCount || 0" />
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover">
          <el-statistic :title="$t('admin.search.todayCount')" :value="stats.todaySearchCount || 0" />
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover">
          <el-statistic :title="$t('admin.search.totalCount')" :value="stats.totalSearchCount || 0" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="24">
        <el-card shadow="hover">
          <template #header>
            <div style="display:flex;justify-content:space-between;align-items:center">
              <span>{{ $t('admin.search.indexStatus') }}</span>
              <el-button type="primary" size="small" @click="reindex" :loading="reindexing">{{ $t('admin.search.rebuildIndex') }}</el-button>
            </div>
          </template>
          <el-descriptions :column="5" border>
            <el-descriptions-item :label="$t('admin.search.totalDocs')">{{ stats.totalDocs || 0 }}</el-descriptions-item>
            <el-descriptions-item label="Tokens">{{ stats.totalTokens || 0 }}</el-descriptions-item>
            <el-descriptions-item :label="$t('search.filter.scenic')">{{ stats.scenicCount || 0 }}</el-descriptions-item>
            <el-descriptions-item :label="$t('search.filter.hotel')">{{ stats.hotelCount || 0 }}</el-descriptions-item>
            <el-descriptions-item :label="$t('search.filter.note')">{{ stats.noteCount || 0 }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>{{ $t('admin.search.hotRanking') }}</template>
          <div ref="hotChartRef" style="height:320px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>{{ $t('admin.search.hotRanking') }} - Top 20</template>
          <el-table :data="hotRanking" stripe size="small" max-height="320">
            <el-table-column type="index" label="#" width="50" />
            <el-table-column prop="keyword" :label="$t('admin.search.keyword')" />
            <el-table-column prop="count" :label="$t('admin.search.searchCount')" width="100" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="hover">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span>{{ $t('admin.search.logs') }}</span>
          <el-input v-model="logKeyword" :placeholder="$t('admin.search.keyword')" style="width:200px" size="small" @keyup.enter="loadLogs" clearable />
        </div>
      </template>
      <el-table :data="logs.records" stripe>
        <el-table-column prop="keyword" :label="$t('admin.search.keyword')" />
        <el-table-column prop="resultTypes" label="Types" width="150" />
        <el-table-column prop="resultCount" :label="$t('admin.search.resultCount')" width="80" />
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column prop="createTime" :label="$t('common.date')" width="170" />
      </el-table>
      <el-pagination
        v-if="logs.total > 10"
        v-model:current-page="logPage"
        :page-size="10"
        :total="logs.total"
        layout="prev, pager, next"
        style="margin-top:12px;justify-content:center"
        @current-change="loadLogs"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { admin } from '../../api/modules'

const { t } = useI18n()

const stats = ref({})
const hotRanking = ref([])
const logs = ref({ records: [], total: 0 })
const logPage = ref(1)
const logKeyword = ref('')
const reindexing = ref(false)
const hotChartRef = ref(null)
let hotChart = null

onMounted(async () => {
  await nextTick()
  initChart()
  loadAll()
})

onBeforeUnmount(() => {
  if (hotChart) hotChart.dispose()
  window.removeEventListener('resize', handleResize)
})

function initChart() {
  if (hotChartRef.value) {
    hotChart = echarts.init(hotChartRef.value)
  }
  window.addEventListener('resize', handleResize)
}

function handleResize() {
  if (hotChart) hotChart.resize()
}

async function loadAll() {
  await Promise.all([loadStats(), loadHotRanking(), loadLogs()])
}

async function loadStats() {
  try {
    const res = await admin.search.stats()
    stats.value = res.data || {}
  } catch {}
}

async function loadHotRanking() {
  try {
    const res = await admin.search.hotRanking({ limit: 20, days: 7 })
    hotRanking.value = res.data || []
    renderChart()
  } catch {}
}

async function loadLogs() {
  try {
    const res = await admin.search.logs({ page: logPage.value, size: 10, keyword: logKeyword.value || undefined })
    logs.value = { records: res.data.records || [], total: Number(res.data.total) || 0 }
  } catch {}
}

function renderChart() {
  if (!hotChart || !hotRanking.value.length) return
  const data = [...hotRanking.value].reverse().slice(0, 15)
  hotChart.setOption({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 80, right: 20, top: 10, bottom: 20 },
    xAxis: { type: 'value' },
    yAxis: { type: 'category', data: data.map(d => d.keyword) },
    series: [{
      type: 'bar',
      data: data.map(d => d.count),
      itemStyle: { color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
        { offset: 0, color: '#409eff' }, { offset: 1, color: '#67c23a' }
      ]) },
      barMaxWidth: 24,
      label: { show: true, position: 'right', fontSize: 11 }
    }]
  }, true)
}

async function reindex() {
  reindexing.value = true
  try {
    await admin.search.reindex()
    ElMessage.success(t('admin.search.rebuildSuccess'))
    await loadStats()
  } catch {
    ElMessage.error('Reindex failed')
  }
  reindexing.value = false
}
</script>
