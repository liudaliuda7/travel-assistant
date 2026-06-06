<template>
  <div class="page-container route-map-page">
    <div class="section-title">智能路线优化</div>

    <div class="map-layout">
      <!-- Left: Spot Selection Panel -->
      <div class="left-panel">
        <el-card class="panel-card">
          <template #header>
            <div class="panel-header clickable" @click="panelSpotExpanded = !panelSpotExpanded">
              <span>选择景点</span>
              <el-icon class="collapse-arrow" :class="{ collapsed: !panelSpotExpanded }"><ArrowUp /></el-icon>
            </div>
          </template>

          <div v-show="panelSpotExpanded" class="panel-body">
            <el-select v-model="selectedCity" placeholder="选择城市" @change="loadSpots" style="width:100%;margin-bottom:12px">
              <el-option v-for="c in cities" :key="c" :label="c" :value="c" />
            </el-select>

            <div class="spot-list">
              <div
                v-for="spot in availableSpots"
                :key="spot.id"
                class="spot-item"
                :class="{ selected: isSelected(spot.id) }"
                @click="toggleSpot(spot)"
              >
                <img :src="spot.cover" class="spot-thumb" />
                <div class="spot-info">
                  <div class="spot-name">{{ spot.name }}</div>
                  <div class="spot-meta">
                    <el-tag size="small" type="info">{{ spot.level || '景区' }}</el-tag>
                    <span class="spot-rating">★ {{ spot.rating }}</span>
                  </div>
                  <div class="spot-time">{{ spot.openTime }}</div>
                </div>
                <el-icon v-if="isSelected(spot.id)" class="check-icon"><CircleCheckFilled /></el-icon>
              </div>
            </div>

            <div class="panel-actions">
              <el-button type="primary" :disabled="selectedSpots.length < 2" @click="optimizeRoute" :loading="optimizing">
                智能优化路线 ({{ selectedSpots.length }})
              </el-button>
            </div>
          </div>
        </el-card>

        <!-- Optimized Route Order (Draggable) -->
        <el-card v-if="routeResult" class="panel-card route-order-card">
          <template #header>
            <div class="panel-header clickable" @click="panelRouteExpanded = !panelRouteExpanded">
              <span>路线顺序</span>
              <div style="display:flex;align-items:center;gap:8px">
                <el-tag type="success" size="small">可拖拽调整</el-tag>
                <el-icon class="collapse-arrow" :class="{ collapsed: !panelRouteExpanded }"><ArrowUp /></el-icon>
              </div>
            </div>
          </template>

          <div v-show="panelRouteExpanded">
            <div class="route-stats">
              <div class="stat-item">
                <span class="stat-label">总距离</span>
                <span class="stat-value">{{ routeResult.totalDistance }} km</span>
              </div>
              <div class="stat-item">
                <span class="stat-label">预计耗时</span>
                <span class="stat-value">{{ formatDuration(routeResult.totalDuration) }}</span>
              </div>
            </div>

            <div class="route-order-list" ref="sortableRef">
              <div
                v-for="(node, idx) in routeResult.route"
                :key="node.spotId"
                class="route-order-item"
                draggable="true"
                @dragstart="onDragStart(idx, $event)"
                @dragover.prevent="onDragOver(idx, $event)"
                @drop="onDrop(idx)"
                @dragend="onDragEnd"
                :class="{ 'drag-over': dragOverIdx === idx }"
              >
                <div class="order-number">{{ idx + 1 }}</div>
                <div class="order-info">
                  <div class="order-name">{{ node.name }}</div>
                  <div class="order-meta" v-if="node.distanceToNext">
                    → {{ node.distanceToNext }}km · {{ node.durationToNext }}分钟
                  </div>
                </div>
                <el-icon class="drag-handle"><Rank /></el-icon>
              </div>
            </div>
          </div>
        </el-card>
      </div>

      <!-- Right: Map -->
      <div class="right-panel">
        <div id="amap-container" class="map-container"></div>
        <div v-if="routeResult" class="map-legend">
          <span class="legend-item"><span class="legend-dot start"></span>起点</span>
          <span class="legend-item"><span class="legend-dot end"></span>终点</span>
          <span class="legend-item"><span class="legend-line"></span>推荐路线</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CircleCheckFilled, Rank, ArrowUp } from '@element-plus/icons-vue'
import { routeOptimize } from '../../api/modules'

const route = useRoute()
const cities = ['北京', '杭州', '上海', '三亚', '黄山', '张家界', '上饶', '昆明']
const selectedCity = ref('')
const availableSpots = ref([])
const selectedSpots = ref([])
const routeResult = ref(null)
const optimizing = ref(false)
const dragIdx = ref(-1)
const dragOverIdx = ref(-1)
const panelSpotExpanded = ref(true)
const panelRouteExpanded = ref(true)

let map = null
let markers = []
let polyline = null
let infoWindow = null

onMounted(() => {
  if (route.query.city) {
    selectedCity.value = route.query.city
  } else {
    selectedCity.value = '北京'
  }
  loadMapScript().then(async () => {
    initMap()
    await loadSpots()
    if (route.query.spotIds) {
      const ids = route.query.spotIds.split(',').map(Number)
      selectedSpots.value = availableSpots.value.filter(s => ids.includes(s.id))
      if (selectedSpots.value.length >= 2) {
        addSpotMarkers()
        await optimizeRoute()
      }
    }
  })
})

onUnmounted(() => {
  if (map) {
    map.destroy()
    map = null
  }
})

function loadMapScript() {
  return new Promise((resolve) => {
    if (window.AMap) {
      resolve()
      return
    }
    window._AMapSecurityConfig = { securityJsCode: '' }
    const script = document.createElement('script')
    script.src = 'https://webapi.amap.com/maps?v=2.0&key=ab043341c2e5ac5dfe66191bf0b3b8f6&plugin=AMap.Driving'
    script.onload = () => resolve()
    document.head.appendChild(script)
  })
}

function initMap() {
  map = new window.AMap.Map('amap-container', {
    zoom: 11,
    center: [116.397428, 39.90923],
    mapStyle: 'amap://styles/fresh',
    scrollWheel: true,
    dragEnable: true,
    zoomEnable: true
  })
  infoWindow = new window.AMap.InfoWindow({ offset: new window.AMap.Pixel(0, -30) })
}

async function loadSpots() {
  if (!selectedCity.value) return
  try {
    const res = await routeOptimize.spots(selectedCity.value)
    availableSpots.value = res.data || []
    selectedSpots.value = []
    routeResult.value = null
    updateMapCenter()
    clearMapOverlays()
  } catch (e) {
    // handled by interceptor
  }
}

function updateMapCenter() {
  if (!map || availableSpots.value.length === 0) return
  const first = availableSpots.value[0]
  map.setCenter([parseFloat(first.longitude), parseFloat(first.latitude)])
  addSpotMarkers()
}

function addSpotMarkers() {
  clearMapOverlays()
  if (!map) return

  availableSpots.value.forEach((spot) => {
    const isInRoute = isSelected(spot.id)
    const marker = new window.AMap.Marker({
      position: [parseFloat(spot.longitude), parseFloat(spot.latitude)],
      title: spot.name,
      content: `<div class="custom-marker ${isInRoute ? 'marker-selected' : ''}">${spot.name.substring(0, 2)}</div>`,
      offset: new window.AMap.Pixel(-15, -15)
    })

    marker.on('click', () => {
      const pos = marker.getPosition()
      map.setCenter(pos)
      map.setZoom(Math.max(map.getZoom(), 13))
      infoWindow.setContent(`
        <div style="padding:8px;min-width:160px">
          <div style="font-weight:700;margin-bottom:4px">${spot.name}</div>
          <div style="font-size:12px;color:#666">
            <div>开放时间：${spot.openTime || '暂无'}</div>
            <div>门票：${spot.ticketPrice > 0 ? '¥' + spot.ticketPrice : '免费'}</div>
            <div>评分：★ ${spot.rating}</div>
          </div>
        </div>
      `)
      infoWindow.open(map, pos)
    })

    map.add(marker)
    markers.push(marker)
  })
}

function clearMapOverlays() {
  markers.forEach(m => map && map.remove(m))
  markers = []
  if (polyline) {
    map && map.remove(polyline)
    polyline = null
  }
}

function isSelected(spotId) {
  return selectedSpots.value.some(s => s.id === spotId)
}

function toggleSpot(spot) {
  const idx = selectedSpots.value.findIndex(s => s.id === spot.id)
  if (idx >= 0) {
    selectedSpots.value.splice(idx, 1)
  } else {
    selectedSpots.value.push(spot)
  }
  addSpotMarkers()
}

async function optimizeRoute() {
  if (selectedSpots.value.length < 2) return
  optimizing.value = true
  try {
    const spotIds = selectedSpots.value.map(s => s.id)
    const res = await routeOptimize.optimize({ spotIds, startTime: '08:00' })
    routeResult.value = res.data
    drawRoute()
    panelSpotExpanded.value = false
    panelRouteExpanded.value = true
    ElMessage.success('路线优化完成')
  } catch (e) {
    ElMessage.error('路线优化失败')
  } finally {
    optimizing.value = false
  }
}

function drawRoute() {
  if (!map || !routeResult.value) return

  clearMapOverlays()

  const route = routeResult.value.route
  const path = route.map(n => [parseFloat(n.longitude), parseFloat(n.latitude)])

  route.forEach((node, idx) => {
    const isStart = idx === 0
    const isEnd = idx === route.length - 1
    let bgColor = '#409EFF'
    if (isStart) bgColor = '#67C23A'
    if (isEnd) bgColor = '#F56C6C'

    const marker = new window.AMap.Marker({
      position: [parseFloat(node.longitude), parseFloat(node.latitude)],
      content: `<div class="route-marker" style="background:${bgColor}">${idx + 1}</div>`,
      offset: new window.AMap.Pixel(-15, -15)
    })

    marker.on('click', () => {
      const pos = marker.getPosition()
      map.setCenter(pos)
      map.setZoom(Math.max(map.getZoom(), 13))
      const timeInfo = node.arriveTime ? `<div>预计到达：${node.arriveTime}</div>` : ''
      const distInfo = node.distanceToNext ? `<div>到下一站：${node.distanceToNext}km · ${node.durationToNext}分钟</div>` : ''
      infoWindow.setContent(`
        <div style="padding:8px;min-width:180px">
          <div style="font-weight:700;margin-bottom:4px">${idx + 1}. ${node.name}</div>
          <div style="font-size:12px;color:#666">
            ${timeInfo}
            <div>门票：${node.ticketPrice > 0 ? '¥' + node.ticketPrice : '免费'}</div>
            ${distInfo}
          </div>
        </div>
      `)
      infoWindow.open(map, pos)
    })

    map.add(marker)
    markers.push(marker)
  })

  polyline = new window.AMap.Polyline({
    path: path,
    strokeColor: '#409EFF',
    strokeWeight: 4,
    strokeOpacity: 0.8,
    strokeStyle: 'solid',
    showDir: true
  })
  map.add(polyline)
  map.setFitView()
}

// Drag and drop reorder
function onDragStart(idx, e) {
  dragIdx.value = idx
  e.dataTransfer.effectAllowed = 'move'
}

function onDragOver(idx, e) {
  dragOverIdx.value = idx
  e.dataTransfer.dropEffect = 'move'
}

async function onDrop(idx) {
  if (dragIdx.value === idx) return
  const route = [...routeResult.value.route]
  const [moved] = route.splice(dragIdx.value, 1)
  route.splice(idx, 0, moved)

  // Recalculate with new order
  const spotIds = route.map(n => n.spotId)
  try {
    const res = await routeOptimize.calculate({ spotIds })
    routeResult.value = res.data
    drawRoute()
  } catch (e) {
    ElMessage.error('重新计算路线失败')
  }
  dragIdx.value = -1
  dragOverIdx.value = -1
}

function onDragEnd() {
  dragIdx.value = -1
  dragOverIdx.value = -1
}

function formatDuration(minutes) {
  if (!minutes) return '0分钟'
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  if (h > 0) return `${h}小时${m > 0 ? m + '分钟' : ''}`
  return `${m}分钟`
}
</script>

<style scoped>
.route-map-page {
  max-width: 1400px;
}

.map-layout {
  display: flex;
  gap: 20px;
  height: calc(100vh - 140px);
  min-height: 600px;
}

.left-panel {
  width: 380px;
  height: calc(100vh - 140px);
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
  overflow-y: auto;
  padding-right: 4px;
}

.right-panel {
  flex: 1;
  position: relative;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.map-container {
  width: 100%;
  height: 100%;
  min-height: 500px;
}

.panel-card {
  border-radius: 10px;
  padding: 4px;
}

.panel-card :deep(.el-card__body) {
  padding: 16px 18px;
}

.panel-card :deep(.el-card__header) {
  padding: 14px 18px;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 700;
}

.panel-header.clickable {
  cursor: pointer;
  user-select: none;
}

.panel-header.clickable:hover {
  color: #409EFF;
}

.collapse-arrow {
  transition: transform 0.3s;
  color: #909399;
  font-size: 16px;
}

.collapse-arrow.collapsed {
  transform: rotate(180deg);
}

.panel-body {
  display: flex;
  flex-direction: column;
}

.spot-list {
  flex: 1;
  overflow-y: auto;
  padding: 4px 0;
}

.spot-item {
  display: flex;
  align-items: center;
  padding: 14px 12px;
  margin-bottom: 8px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s;
  position: relative;
  gap: 12px;
  border: 1px solid transparent;
}

.spot-item:last-child {
  margin-bottom: 0;
}

.spot-item:hover {
  background: #f5f7fa;
  border-color: #ebeef5;
}

.spot-item.selected {
  background: #ecf5ff;
  border: 1px solid #b3d8ff;
}

.spot-thumb {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
}

.spot-info {
  flex: 1;
  min-width: 0;
}

.spot-name {
  font-weight: 600;
  font-size: 14px;
  margin-bottom: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.spot-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.spot-rating {
  font-size: 12px;
  color: #e6a23c;
}

.spot-time {
  font-size: 12px;
  color: #909399;
}

.check-icon {
  color: #409EFF;
  font-size: 22px;
}

.panel-actions {
  padding-top: 16px;
  text-align: center;
}

.panel-actions .el-button {
  width: 100%;
}

.route-stats {
  display: flex;
  gap: 16px;
  padding: 14px;
  background: #f5f7fa;
  border-radius: 10px;
  margin-bottom: 14px;
}

.stat-item {
  flex: 1;
  text-align: center;
}

.stat-label {
  display: block;
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
}

.stat-value {
  font-size: 18px;
  font-weight: 700;
  color: #303133;
}

.route-order-list {
  max-height: 320px;
  overflow-y: auto;
  padding: 4px 0;
}

.route-order-item {
  display: flex;
  align-items: center;
  padding: 14px 12px;
  margin-bottom: 8px;
  border-radius: 8px;
  gap: 12px;
  cursor: grab;
  transition: all 0.2s;
  border: 1px solid #f0f0f0;
  background: #fafafa;
}

.route-order-item:last-child {
  margin-bottom: 0;
}

.route-order-item:hover {
  background: #f5f7fa;
  border-color: #e0e0e0;
}

.route-order-item.drag-over {
  border-color: #409EFF;
  background: #ecf5ff;
}

.order-number {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: #409EFF;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 14px;
  flex-shrink: 0;
}

.order-info {
  flex: 1;
}

.order-name {
  font-weight: 600;
  font-size: 14px;
}

.order-meta {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

.drag-handle {
  color: #c0c4cc;
  cursor: grab;
  font-size: 18px;
}

.map-legend {
  position: absolute;
  bottom: 16px;
  left: 16px;
  background: white;
  padding: 10px 18px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  display: flex;
  gap: 18px;
  font-size: 13px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.legend-dot.start { background: #67C23A; }
.legend-dot.end { background: #F56C6C; }

.legend-line {
  width: 20px;
  height: 3px;
  background: #409EFF;
  border-radius: 2px;
}

.route-order-card {
  flex-shrink: 0;
}
</style>

<style>
.custom-marker {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: #909399;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 700;
  border: 2px solid white;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.3);
}

.custom-marker.marker-selected {
  background: #409EFF;
}

.route-marker {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
  border: 2px solid white;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.3);
}
</style>
