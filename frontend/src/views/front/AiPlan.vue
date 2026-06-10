<template>
  <div class="page-container">
    <div class="section-title">{{ $t('ai.plan.title') }}</div>

    <!-- Input Form -->
    <el-card style="margin-bottom:24px">
      <div class="plan-form-row">
        <div class="plan-form-item">
          <label>{{ $t('ai.plan.destination') }}</label>
          <el-input v-model="form.city" :placeholder="$t('ai.plan.cityPlaceholder')" />
        </div>
        <div class="plan-form-item">
          <label>{{ $t('common.days') }}</label>
          <el-input-number v-model="form.days" :min="1" :max="15" controls-position="right" />
        </div>
        <div class="plan-form-item">
          <label>{{ $t('ai.plan.budgetLabel') }}</label>
          <el-input-number v-model="form.budget" :min="100" :step="500" controls-position="right" />
        </div>
        <el-button type="primary" size="large" :loading="loading" @click="generate" style="align-self:flex-end">
          {{ $t('ai.plan.generateBtn') }}
        </el-button>
      </div>
    </el-card>

    <!-- Result -->
    <div v-if="result">
      <el-card style="margin-bottom:16px">
        <div class="result-header">
          <div>
            <span style="font-size:20px;font-weight:700">{{ result.city }} {{ result.days }}{{ $t('ai.plan.dayPlan') }}</span>
            <el-tag style="margin-left:12px" type="success">{{ $t('ai.plan.aiGenerated') }}</el-tag>
            <el-tag v-if="result.overBudget" style="margin-left:8px" type="danger">{{ $t('ai.plan.overBudget') }}</el-tag>
          </div>
          <div class="result-stats">
            <span>{{ $t('common.budget') }} ¥{{ result.budget }}</span>
            <span :style="result.overBudget ? 'color:#f56c6c;font-weight:700' : ''">{{ $t('ai.plan.estimatedCost') }} ¥{{ result.totalCost }}</span>
            <span>{{ $t('ai.plan.scenicCount', { count: result.scenicCount }) }}</span>
            <span>{{ $t('ai.plan.hotelCount', { count: result.hotelCount }) }}</span>
            <span>{{ $t('ai.plan.foodCount', { count: result.foodCount }) }}</span>
          </div>
          <!-- Weather Tips -->
          <div v-if="result.weatherTips && result.weatherTips.length" class="weather-tips-section">
            <div v-for="(tip, i) in result.weatherTips" :key="'wt'+i" class="weather-tip-item">
              <el-alert :title="tip" type="info" show-icon :closable="false" style="margin-bottom:6px">
                <template #title>
                  <span>🌦 {{ tip }}</span>
                </template>
              </el-alert>
            </div>
          </div>
          <!-- Weather Summary Card -->
          <div v-if="result.weather" class="weather-summary-card">
            <div class="weather-summary-left">
              <span class="ws-temp">{{ result.weather.temp }}°C</span>
              <span class="ws-text">{{ result.weather.text }}</span>
            </div>
            <div class="weather-summary-right">
              <span>{{ result.weather.windDir }} {{ result.weather.windScale }}{{ $t('common.level') }}</span>
              <span>{{ $t('scenic.weather.humidity') }} {{ result.weather.humidity }}%</span>
              <span v-if="result.airQuality">AQI {{ result.airQuality.aqi }} {{ result.airQuality.category }}</span>
            </div>
          </div>
          <div v-if="result.warnings && result.warnings.length" style="margin-top:8px">
            <el-alert v-for="(w, i) in result.warnings" :key="i" :title="w" type="warning" show-icon :closable="false" style="margin-bottom:6px" />
          </div>
        </div>
      </el-card>

      <!-- Day cards -->
      <el-card v-for="day in result.schedule" :key="day.day" style="margin-bottom:16px">
        <template #header>
          <div style="display:flex;align-items:center;justify-content:space-between">
            <span style="font-size:16px;font-weight:700">{{ $t('ai.plan.dayN', { n: day.day }) }}</span>
            <span v-if="day.weather" class="day-weather-badge">
              {{ day.weather.text }} {{ day.weather.tempMin }}°~{{ day.weather.tempMax }}°
            </span>
          </div>
        </template>

        <!-- Morning -->
        <div v-if="day.morning" class="period-block">
          <div class="period-label morning">{{ $t('common.morning') }}</div>
          <div class="period-content">
            <img v-if="day.morning.cover" :src="day.morning.cover" class="period-cover" />
            <div class="period-info">
              <div class="period-name">{{ day.morning.name }}</div>
              <div class="period-desc">{{ day.morning.description }}</div>
              <div class="period-meta">
                <el-tag size="small">{{ day.morning.type === 'scenic' ? $t('common.type.scenic') : $t('common.type.food') }}</el-tag>
                <span v-if="day.morning.price">¥{{ day.morning.price }}</span>
                <span v-if="day.morning.rating">{{ $t('common.rating') }} {{ day.morning.rating }}</span>
              </div>
              <div v-if="day.morning.tip" class="weather-tip-inline">💡 {{ day.morning.tip }}</div>
            </div>
          </div>
        </div>

        <!-- Noon Rest (high temp) -->
        <div v-if="day.noon" class="period-block noon-rest-block">
          <div class="period-label noon">🌡 {{ $t('ai.plan.noonRest') }}</div>
          <div class="noon-rest-content">
            <span class="noon-rest-name">{{ day.noon.name }}</span>
            <span class="noon-rest-desc">{{ day.noon.description }}</span>
            <span v-if="day.noon.tip" class="weather-tip-inline">💡 {{ day.noon.tip }}</span>
          </div>
        </div>

        <!-- Afternoon -->
        <div v-if="day.afternoon" class="period-block">
          <div class="period-label afternoon">{{ $t('common.afternoon') }}</div>
          <div class="period-content">
            <img v-if="day.afternoon.cover" :src="day.afternoon.cover" class="period-cover" />
            <div class="period-info">
              <div class="period-name">{{ day.afternoon.name }}</div>
              <div class="period-desc">{{ day.afternoon.description }}</div>
              <div class="period-meta">
                <el-tag size="small">{{ day.afternoon.type === 'scenic' ? $t('common.type.scenic') : $t('common.type.food') }}</el-tag>
                <span v-if="day.afternoon.price">¥{{ day.afternoon.price }}</span>
                <span v-if="day.afternoon.rating">{{ $t('common.rating') }} {{ day.afternoon.rating }}</span>
              </div>
              <div v-if="day.afternoon.tip" class="weather-tip-inline">💡 {{ day.afternoon.tip }}</div>
            </div>
          </div>
        </div>

        <!-- Evening -->
        <div v-if="day.evening" class="period-block">
          <div class="period-label evening">{{ $t('common.evening') }}</div>
          <div class="period-content evening-content">
            <div v-if="day.evening.foodName" class="evening-item">
              <img v-if="day.evening.foodCover" :src="day.evening.foodCover" class="period-cover-sm" />
              <div>
                <div class="period-name">{{ day.evening.foodName }}</div>
                <div class="period-meta"><el-tag size="small" type="warning">{{ $t('common.type.food') }}</el-tag><span v-if="day.evening.foodPrice">¥{{ day.evening.foodPrice }}</span></div>
              </div>
            </div>
            <div v-if="day.evening.hotelName" class="evening-item">
              <img v-if="day.evening.hotelCover" :src="day.evening.hotelCover" class="period-cover-sm" />
              <div>
                <div class="period-name">{{ day.evening.hotelName }}</div>
                <div class="period-meta"><el-tag size="small" type="info">{{ $t('ai.plan.accommodation') }}</el-tag><span>{{ day.evening.hotelStar }}{{ $t('common.star') }}</span><span v-if="day.evening.hotelPrice">¥{{ day.evening.hotelPrice }}{{ $t('common.perNight') }}</span></div>
              </div>
            </div>
          </div>
        </div>
      </el-card>

      <!-- Save button -->
      <div style="text-align:center;padding:24px 0">
        <el-button type="success" size="large" @click="savePlan" :loading="saving">
          {{ $t('ai.plan.saveBtn') }}
        </el-button>
        <el-button type="warning" size="large" @click="viewOnMap">
          {{ $t('ai.plan.viewOnMap') }}
        </el-button>
        <el-button type="primary" size="large" @click="showImportDialog" :loading="importing">
          {{ $t('ai.plan.importWhiteboard') }}
        </el-button>
      </div>
    </div>

    <!-- Import to whiteboard dialog -->
    <el-dialog v-model="importDialogVisible" :title="$t('ai.plan.importDialog.title')" width="440px">
      <div v-if="myRooms.length === 0" style="text-align:center;color:#999;padding:20px 0">
        {{ $t('ai.plan.importDialog.noRooms') }}
      </div>
      <div v-else class="room-select-list">
        <div
          v-for="r in myRooms"
          :key="r.roomCode"
          class="room-select-item"
          :class="{ active: selectedRoomCode === r.roomCode }"
          @click="selectedRoomCode = r.roomCode"
        >
          <div class="room-select-name">{{ r.roomName }}</div>
          <div class="room-select-code">{{ $t('room.roomCode') }}{{ r.roomCode }}</div>
        </div>
      </div>
      <template #footer>
        <el-button @click="importDialogVisible = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="doImport" :disabled="!selectedRoomCode" :loading="importing">{{ $t('ai.plan.importDialog.confirm') }}</el-button>
      </template>
    </el-dialog>

    <!-- Empty state -->
    <el-empty v-if="!result && !loading" :description="$t('ai.plan.emptyHint')" />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { ai, user, room } from '../../api/modules'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const importing = ref(false)
const importDialogVisible = ref(false)
const myRooms = ref([])
const selectedRoomCode = ref('')
const result = ref(null)
const form = reactive({
  city: '',
  days: 3,
  budget: 3000
})

onMounted(() => {
  if (route.query.city) form.city = route.query.city
  if (route.query.days) form.days = parseInt(route.query.days)
  if (route.query.budget) form.budget = parseInt(route.query.budget)
  if (form.city) generate()
})

async function generate() {
  if (!form.city) return ElMessage.warning(t('ai.plan.cityRequired'))
  loading.value = true
  result.value = null
  try {
    const res = await ai.generatePlan({ city: form.city, days: form.days, budget: form.budget })
    result.value = res.data
  } catch (e) {
    // error already shown by interceptor
  } finally {
    loading.value = false
  }
}

async function savePlan() {
  saving.value = true
  try {
    const detail = JSON.stringify(result.value.schedule)
    await user.savePlan({
      title: `AI规划·${result.value.city}${result.value.days}日游`,
      city: result.value.city,
      budget: result.value.budget,
      detail: detail,
      status: 'CONFIRMED',
      source: 'AI'
    })
    ElMessage.success(t('ai.plan.saved'))
    router.push('/front/me/plans')
  } catch (e) {
    ElMessage.error(t('ai.plan.saveFailed'))
  } finally {
    saving.value = false
  }
}

function viewOnMap() {
  if (!result.value) return
  const spotIds = []
  for (const day of result.value.schedule) {
    if (day.morning && day.morning.type === 'scenic') spotIds.push(day.morning.id)
    if (day.afternoon && day.afternoon.type === 'scenic') spotIds.push(day.afternoon.id)
  }
  if (spotIds.length < 2) {
    ElMessage.warning(t('ai.plan.notEnoughSpots'))
    return
  }
  router.push({ path: '/front/route-map', query: { city: result.value.city, spotIds: spotIds.join(',') } })
}

async function showImportDialog() {
  try {
    const res = await room.list()
    myRooms.value = res.data || []
    selectedRoomCode.value = ''
    importDialogVisible.value = true
  } catch (e) {
    ElMessage.error(t('common.pleaseLogin'))
  }
}

async function doImport() {
  if (!selectedRoomCode.value) return
  importing.value = true
  try {
    const items = []
    for (const day of result.value.schedule) {
      const dayIndex = day.day - 1
      if (day.morning) {
        items.push({
          dayIndex,
          timeSlot: 'MORNING',
          itemType: 'SCENIC',
          itemId: day.morning.id,
          itemName: day.morning.name,
          itemCover: day.morning.cover || '',
          sortOrder: 0
        })
      }
      if (day.afternoon) {
        items.push({
          dayIndex,
          timeSlot: 'AFTERNOON',
          itemType: day.afternoon.type === 'scenic' ? 'SCENIC' : 'FOOD',
          itemId: day.afternoon.id,
          itemName: day.afternoon.name,
          itemCover: day.afternoon.cover || '',
          sortOrder: 0
        })
      }
      if (day.evening) {
        if (day.evening.foodId) {
          items.push({
            dayIndex,
            timeSlot: 'EVENING',
            itemType: 'FOOD',
            itemId: day.evening.foodId,
            itemName: day.evening.foodName,
            itemCover: day.evening.foodCover || '',
            sortOrder: 0
          })
        }
        if (day.evening.hotelId) {
          items.push({
            dayIndex,
            timeSlot: 'EVENING',
            itemType: 'HOTEL',
            itemId: day.evening.hotelId,
            itemName: day.evening.hotelName,
            itemCover: day.evening.hotelCover || '',
            sortOrder: 1
          })
        }
      }
    }
    await room.whiteboardImport(selectedRoomCode.value, { items, days: result.value.days })
    ElMessage.success(t('ai.plan.importSuccess'))
    importDialogVisible.value = false
    router.push('/front/room/' + selectedRoomCode.value + '?tab=whiteboard')
  } catch (e) {
    ElMessage.error(t('ai.plan.importFailed'))
  } finally {
    importing.value = false
  }
}
</script>

<style scoped>
.plan-form-row { display: flex; align-items: flex-end; gap: 16px; flex-wrap: wrap; }
.plan-form-item { display: flex; flex-direction: column; gap: 6px; }
.plan-form-item label { font-size: 13px; color: #666; font-weight: 600; }
.result-header { display: flex; flex-direction: column; gap: 10px; }
.result-stats { display: flex; gap: 20px; color: #666; font-size: 14px; flex-wrap: wrap; }
.period-block { padding: 16px 0; border-bottom: 1px dashed #eee; }
.period-block:last-child { border-bottom: none; }
.period-label { display: inline-block; padding: 2px 12px; border-radius: 12px; font-size: 13px; font-weight: 600; color: #fff; margin-bottom: 10px; }
.period-label.morning { background: #67c23a; }
.period-label.afternoon { background: #e6a23c; }
.period-label.evening { background: #409eff; }
.period-label.noon { background: #f56c6c; color: #fff; }
.period-content { display: flex; gap: 16px; align-items: flex-start; }
.period-cover { width: 120px; height: 80px; object-fit: cover; border-radius: 6px; flex-shrink: 0; }
.period-cover-sm { width: 80px; height: 56px; object-fit: cover; border-radius: 4px; flex-shrink: 0; }
.period-info { flex: 1; }
.period-name { font-size: 15px; font-weight: 700; margin-bottom: 4px; }
.period-desc { font-size: 13px; color: #666; margin-bottom: 6px; }
.period-meta { display: flex; align-items: center; gap: 10px; font-size: 13px; color: #999; }
.evening-content { flex-direction: column; gap: 12px; }
.evening-item { display: flex; gap: 12px; align-items: center; }
.room-select-list { display: flex; flex-direction: column; gap: 10px; }
.room-select-item { display: flex; align-items: center; justify-content: space-between; padding: 12px 16px; border: 2px solid #e4e7ed; border-radius: 8px; cursor: pointer; transition: all 0.2s; }
.room-select-item:hover { border-color: #409eff; background: #f0f7ff; }
.room-select-item.active { border-color: #409eff; background: #ecf5ff; }
.room-select-name { font-size: 15px; font-weight: 600; color: #303133; }
.room-select-code { font-size: 12px; color: #909399; }
.weather-tips-section { margin-top: 8px; }
.weather-summary-card {
  margin-top: 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 10px;
  color: #fff;
}
.weather-summary-left { display: flex; align-items: center; gap: 12px; }
.ws-temp { font-size: 24px; font-weight: 700; }
.ws-text { font-size: 14px; }
.weather-summary-right { display: flex; gap: 16px; font-size: 12px; opacity: 0.9; }
.day-weather-badge {
  font-size: 12px;
  padding: 2px 10px;
  background: #ecf5ff;
  color: #409eff;
  border-radius: 12px;
  font-weight: 500;
}
.weather-tip-inline {
  margin-top: 6px;
  font-size: 12px;
  color: #e6a23c;
  background: #fdf6ec;
  padding: 4px 10px;
  border-radius: 4px;
  display: inline-block;
}
.noon-rest-block { background: #fff7f0; border-radius: 8px; padding: 12px 16px !important; margin: 8px 0; }
.noon-rest-content { display: flex; flex-direction: column; gap: 4px; }
.noon-rest-name { font-weight: 600; font-size: 14px; color: #f56c6c; }
.noon-rest-desc { font-size: 13px; color: #666; }
</style>
