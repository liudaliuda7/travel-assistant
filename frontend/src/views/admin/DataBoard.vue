<template>
  <div class="data-board">
    <div class="board-header">
      <h2>{{ $t('admin.dataBoard.title') }}</h2>
      <div class="period-selector">
        <el-radio-group v-model="period" @change="fetchAll">
          <el-radio-button label="day">{{ $t('admin.dataBoard.today') }}</el-radio-button>
          <el-radio-button label="week">{{ $t('admin.dataBoard.week') }}</el-radio-button>
          <el-radio-button label="month">{{ $t('admin.dataBoard.month') }}</el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <!-- 景点热度排行 -->
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="24">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>{{ drillCity ? `${drillCity} - ${$t('admin.dataBoard.scenicHeatCity')}` : $t('admin.dataBoard.scenicHeat') }}</span>
              <el-button v-if="drillCity" type="primary" link @click="exitDrill">{{ $t('admin.dataBoard.backToCity') }}</el-button>
            </div>
          </template>
          <div ref="heatChartRef" style="height:360px"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 漏斗 + AI统计 -->
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>{{ $t('admin.dataBoard.funnel') }}</span></template>
          <div ref="funnelChartRef" style="height:360px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>{{ $t('admin.dataBoard.aiStats') }}</span></template>
          <div ref="aiChartRef" style="height:360px"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 白板协作活跃度 -->
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="24">
        <el-card shadow="hover">
          <template #header><span>{{ $t('admin.dataBoard.whiteboardActivity') }}</span></template>
          <el-row :gutter="16" style="margin-bottom:16px">
            <el-col :span="6">
              <div class="stat-card">
                <div class="stat-value">{{ whiteboardData.activeRooms || 0 }}</div>
                <div class="stat-label">{{ $t('admin.dataBoard.activeRooms') }}</div>
              </div>
            </el-col>
            <el-col :span="6">
              <div class="stat-card">
                <div class="stat-value">{{ whiteboardData.totalMembers || 0 }}</div>
                <div class="stat-label">{{ $t('admin.dataBoard.totalMembers') }}</div>
              </div>
            </el-col>
            <el-col :span="6">
              <div class="stat-card">
                <div class="stat-value">{{ whiteboardData.totalOperations || 0 }}</div>
                <div class="stat-label">{{ $t('admin.dataBoard.totalOperations') }}</div>
              </div>
            </el-col>
            <el-col :span="6">
              <div class="stat-card">
                <div class="stat-value">{{ whiteboardData.avgOpsPerUser || 0 }}</div>
                <div class="stat-label">{{ $t('admin.dataBoard.avgOps') }}</div>
              </div>
            </el-col>
          </el-row>
          <div ref="wbChartRef" style="height:260px"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 热门路线热力图 -->
    <el-row :gutter="16">
      <el-col :span="24">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>{{ $t('admin.dataBoard.routeHeatmap') }}</span>
              <el-tag type="info" size="small">{{ $t('admin.dataBoard.totalOptimizations') }}{{ routeHeatmapData.totalOptimizations || 0 }}</el-tag>
            </div>
          </template>
          <el-row :gutter="16" style="margin-bottom:16px">
            <el-col :span="16">
              <div id="route-heatmap-container" style="height:400px;border-radius:8px;overflow:auto"></div>
            </el-col>
            <el-col :span="8">
              <div class="heatmap-sidebar">
                <h4>{{ $t('admin.dataBoard.spotRanking') }}</h4>
                <div v-for="(point, idx) in (routeHeatmapData.heatPoints || []).slice(0, 8)" :key="idx" class="heat-rank-item">
                  <span class="rank-num" :class="{ top3: idx < 3 }">{{ idx + 1 }}</span>
                  <span class="rank-name">{{ point.name }}</span>
                  <span class="rank-city">{{ point.city }}</span>
                  <span class="rank-count">{{ point.count }}{{ $t('admin.dataBoard.times') }}</span>
                </div>
                <h4 style="margin-top:16px">{{ $t('admin.dataBoard.cityFrequency') }}</h4>
                <div ref="cityFreqChartRef" style="height:180px"></div>
              </div>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { admin } from '../../api/modules'

const { t } = useI18n()
const period = ref('month')
const drillCity = ref('')
const whiteboardData = ref({})
const routeHeatmapData = ref({})

const heatChartRef = ref(null)
const funnelChartRef = ref(null)
const aiChartRef = ref(null)
const wbChartRef = ref(null)
const cityFreqChartRef = ref(null)

let heatChart = null
let funnelChart = null
let aiChart = null
let wbChart = null
let cityFreqChart = null
let routeHeatmapMap = null

onMounted(() => {
  nextTick(() => {
    initCharts()
    fetchAll()
    loadHeatmapMap()
    window.addEventListener('resize', handleResize)
  })
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  heatChart?.dispose()
  funnelChart?.dispose()
  aiChart?.dispose()
  wbChart?.dispose()
  cityFreqChart?.dispose()
  if (routeHeatmapMap) routeHeatmapMap.destroy()
})

function initCharts() {
  heatChart = echarts.init(heatChartRef.value)
  funnelChart = echarts.init(funnelChartRef.value)
  aiChart = echarts.init(aiChartRef.value)
  wbChart = echarts.init(wbChartRef.value)

  heatChart.on('click', (params) => {
    if (!drillCity.value && params.name) {
      drillCity.value = params.name
      fetchScenicHeat()
    }
  })
}

function handleResize() {
  heatChart?.resize()
  funnelChart?.resize()
  aiChart?.resize()
  wbChart?.resize()
  cityFreqChart?.resize()
}

function fetchAll() {
  fetchScenicHeat()
  fetchUserFunnel()
  fetchAiPlanStats()
  fetchWhiteboardActivity()
  fetchRouteHeatmap()
}

function exitDrill() {
  drillCity.value = ''
  fetchScenicHeat()
}

async function fetchScenicHeat() {
  const params = { period: period.value }
  if (drillCity.value) params.city = drillCity.value
  const res = await admin.analytics.scenicHeat(params)
  const data = res.data

  if (drillCity.value) {
    const ranking = data.ranking || []
    heatChart.setOption({
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' },
        formatter(params) {
          const d = params[0]
          const item = ranking[d.dataIndex]
          return `<b>${d.name}</b><br/>
            ${t('admin.dataBoard.tooltip.heat')}${item.heat}<br/>
            ${t('admin.dataBoard.tooltip.orders')}${item.orderCount}<br/>
            ${t('admin.dataBoard.tooltip.comments')}${item.commentCount}<br/>
            ${t('admin.dataBoard.tooltip.favorites')}${item.favoriteCount}`
        }
      },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: {
        type: 'category',
        data: ranking.map(i => i.scenicName),
        axisLabel: { rotate: 30, fontSize: 11 }
      },
      yAxis: { type: 'value', name: t('admin.dataBoard.heatIndex') },
      series: [{
        type: 'bar',
        data: ranking.map(i => ({
          value: i.heat,
          itemStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#ff6b6b' },
            { offset: 1, color: '#feca57' }
          ])}
        })),
        barMaxWidth: 40
      }]
    }, true)
  } else {
    const cityHeat = data.cityHeat || {}
    const cities = Object.keys(cityHeat)
    const values = Object.values(cityHeat)
    heatChart.setOption({
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' },
        formatter: `{b}: ${t('admin.dataBoard.heatIndex')} {c}<br/><span style="color:#999;font-size:11px">${t('admin.dataBoard.clickForDetail')}</span>`
      },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: {
        type: 'category',
        data: cities,
        axisLabel: { fontSize: 12 }
      },
      yAxis: { type: 'value', name: t('admin.dataBoard.heatIndex') },
      series: [{
        type: 'bar',
        data: values.map((v, i) => ({
          value: v,
          itemStyle: {
            color: ['#5470c6', '#91cc75', '#fac858', '#ee6666', '#73c0de', '#3ba272', '#fc8452', '#9a60b4'][i % 8]
          }
        })),
        barMaxWidth: 50,
        label: { show: true, position: 'top', fontSize: 12 }
      }]
    }, true)
  }
}

async function fetchUserFunnel() {
  const res = await admin.analytics.userFunnel({ period: period.value })
  const data = res.data
  funnelChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c}' },
    series: [{
      type: 'funnel',
      left: '10%',
      width: '80%',
      top: 20,
      bottom: 20,
      min: 0,
      max: data.homepageVisits || 100,
      minSize: '20%',
      maxSize: '100%',
      sort: 'descending',
      gap: 4,
      label: {
        show: true,
        position: 'inside',
        formatter: '{b}\n{c}',
        fontSize: 13
      },
      itemStyle: { borderWidth: 0 },
      data: [
        { value: data.homepageVisits, name: t('admin.dataBoard.funnel.homepage'), itemStyle: { color: '#5470c6' } },
        { value: data.detailViews, name: t('admin.dataBoard.funnel.detail'), itemStyle: { color: '#91cc75' } },
        { value: data.placeOrders, name: t('admin.dataBoard.funnel.order'), itemStyle: { color: '#fac858' } },
        { value: data.completedOrders, name: t('admin.dataBoard.funnel.completed'), itemStyle: { color: '#ee6666' } }
      ]
    }]
  }, true)
}

async function fetchAiPlanStats() {
  const res = await admin.analytics.aiPlanStats({ period: period.value })
  const data = res.data
  aiChart.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    grid: { top: 40, bottom: 80 },
    series: [
      {
        type: 'pie',
        radius: ['35%', '55%'],
        center: ['30%', '45%'],
        label: { formatter: `{b}\n{c}${t('admin.dataBoard.unit')} ({d}%)` },
        data: [
          { value: data.aiPlans, name: t('admin.dataBoard.ai.aiGenerated'), itemStyle: { color: '#5470c6' } },
          { value: data.manualPlans, name: t('admin.dataBoard.ai.manual'), itemStyle: { color: '#91cc75' } }
        ]
      },
      {
        type: 'gauge',
        center: ['75%', '35%'],
        radius: '40%',
        startAngle: 200,
        endAngle: -20,
        min: 0,
        max: 100,
        pointer: { show: true, length: '60%', width: 4 },
        axisLine: {
          lineStyle: {
            width: 15,
            color: [[0.3, '#91cc75'], [0.7, '#fac858'], [1, '#ee6666']]
          }
        },
        axisTick: { show: false },
        splitLine: { show: false },
        axisLabel: { show: false },
        title: { offsetCenter: [0, '70%'], fontSize: 12, color: '#666' },
        detail: { offsetCenter: [0, '45%'], fontSize: 18, fontWeight: 'bold', formatter: '{value}%' },
        data: [{ value: data.aiSatisfactionRate, name: t('admin.dataBoard.ai.satisfaction') }]
      },
      {
        type: 'gauge',
        center: ['75%', '78%'],
        radius: '28%',
        startAngle: 200,
        endAngle: -20,
        min: 0,
        max: 100,
        pointer: { show: true, length: '60%', width: 3 },
        axisLine: {
          lineStyle: {
            width: 10,
            color: [[0.3, '#91cc75'], [0.6, '#fac858'], [1, '#ee6666']]
          }
        },
        axisTick: { show: false },
        splitLine: { show: false },
        axisLabel: { show: false },
        title: { offsetCenter: [0, '75%'], fontSize: 11, color: '#666' },
        detail: { offsetCenter: [0, '45%'], fontSize: 14, fontWeight: 'bold', formatter: '{value}%' },
        data: [{ value: data.budgetOverrunRate, name: t('admin.dataBoard.ai.overrunRate') }]
      }
    ]
  }, true)
}

async function fetchWhiteboardActivity() {
  const res = await admin.analytics.whiteboardActivity({ period: period.value })
  const data = res.data
  whiteboardData.value = data

  const dailyTrend = data.dailyTrend || {}
  const dates = Object.keys(dailyTrend).sort()
  const values = dates.map(d => dailyTrend[d])

  wbChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: {
      type: 'category',
      data: dates.map(d => d.substring(5)),
      axisLabel: { fontSize: 11 }
    },
    yAxis: { type: 'value', name: t('admin.dataBoard.operations') },
    series: [{
      type: 'line',
      data: values,
      smooth: true,
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(84,112,198,0.4)' },
          { offset: 1, color: 'rgba(84,112,198,0.05)' }
        ])
      },
      lineStyle: { width: 2, color: '#5470c6' },
      itemStyle: { color: '#5470c6' }
    }]
  }, true)
}

function loadHeatmapMap() {
  if (window.AMap) {
    initHeatmapMap()
    return
  }
  window._AMapSecurityConfig = { securityJsCode: '' }
  const script = document.createElement('script')
  script.src = 'https://webapi.amap.com/maps?v=2.0&key=ab043341c2e5ac5dfe66191bf0b3b8f6&plugin=AMap.HeatMap'
  script.onload = () => initHeatmapMap()
  document.head.appendChild(script)
}

function initHeatmapMap() {
  const container = document.getElementById('route-heatmap-container')
  if (!container) return
  routeHeatmapMap = new window.AMap.Map('route-heatmap-container', {
    zoom: 5,
    center: [108.5, 34.0],
    mapStyle: 'amap://styles/fresh'
  })
}

async function fetchRouteHeatmap() {
  const res = await admin.analytics.routeHeatmap({ period: period.value })
  routeHeatmapData.value = res.data || {}

  // Render city frequency chart
  nextTick(() => {
    if (!cityFreqChart && cityFreqChartRef.value) {
      cityFreqChart = echarts.init(cityFreqChartRef.value)
    }
    const cityFreq = routeHeatmapData.value.cityFrequency || {}
    const cities = Object.keys(cityFreq)
    const values = Object.values(cityFreq)
    if (cityFreqChart) {
      cityFreqChart.setOption({
        tooltip: { trigger: 'axis' },
        grid: { left: 0, right: 0, top: 10, bottom: 0, containLabel: true },
        xAxis: { type: 'category', data: cities, axisLabel: { fontSize: 11 } },
        yAxis: { type: 'value', show: false },
        series: [{
          type: 'bar',
          data: values.map((v, i) => ({
            value: v,
            itemStyle: { color: ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399'][i % 5] }
          })),
          barMaxWidth: 24,
          label: { show: true, position: 'top', fontSize: 11 }
        }]
      }, true)
    }
  })

  // Update map with heatmap points
  if (routeHeatmapMap && routeHeatmapData.value.heatPoints) {
    // Add markers for heat points
    routeHeatmapData.value.heatPoints.forEach(point => {
      const size = Math.min(12 + point.count * 4, 36)
      const marker = new window.AMap.Marker({
        position: [parseFloat(point.longitude), parseFloat(point.latitude)],
        content: `<div style="width:${size}px;height:${size}px;border-radius:50%;background:rgba(255,75,75,${Math.min(0.3 + point.count * 0.15, 0.9)});border:2px solid rgba(255,75,75,0.8);display:flex;align-items:center;justify-content:center;font-size:10px;color:#fff;font-weight:700">${point.count}</div>`,
        offset: new window.AMap.Pixel(-size / 2, -size / 2)
      })
      marker.setLabel({
        content: point.name,
        offset: new window.AMap.Pixel(0, 5),
        direction: 'bottom'
      })
      marker.on('click', () => {
        routeHeatmapMap.setCenter(marker.getPosition())
        routeHeatmapMap.setZoom(13)
      })
      routeHeatmapMap.add(marker)
    })
    routeHeatmapMap.setFitView()
  }
}
</script>

<style scoped>
.data-board {
  padding: 0;
}
.board-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}
.board-header h2 {
  margin: 0;
  font-size: 20px;
}
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stat-card {
  text-align: center;
  padding: 12px 0;
  background: linear-gradient(135deg, #f5f7fa 0%, #eef2f7 100%);
  border-radius: 8px;
}
.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #409eff;
}
.stat-label {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.heatmap-sidebar h4 {
  margin: 0 0 8px 0;
  font-size: 14px;
  color: #303133;
}

.heat-rank-item {
  display: flex;
  align-items: center;
  padding: 6px 0;
  border-bottom: 1px solid #f5f5f5;
  gap: 8px;
}

.rank-num {
  width: 20px;
  height: 20px;
  border-radius: 4px;
  background: #e0e0e0;
  color: #666;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  flex-shrink: 0;
}

.rank-num.top3 {
  background: #ff6b6b;
  color: white;
}

.rank-name {
  flex: 1;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rank-city {
  font-size: 11px;
  color: #999;
}

.rank-count {
  font-size: 12px;
  font-weight: 700;
  color: #409EFF;
}
</style>
