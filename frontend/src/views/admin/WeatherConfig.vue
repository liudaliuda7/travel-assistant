<template>
  <div>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:20px">
      <h2 style="margin:0">{{ $t('admin.weather.title') }}</h2>
      <el-button type="danger" @click="clearCache" :loading="clearing">{{ $t('admin.weather.clearCache') }}</el-button>
    </div>

    <!-- Stats Cards -->
    <el-row :gutter="16" style="margin-bottom:24px">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value">{{ stats.apiCallCount || 0 }}</div>
          <div class="stat-label">{{ $t('admin.weather.apiCalls') }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value" style="color:#67c23a">{{ stats.cacheHitCount || 0 }}</div>
          <div class="stat-label">{{ $t('admin.weather.cacheHit') }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value" style="color:#f56c6c">{{ stats.cacheMissCount || 0 }}</div>
          <div class="stat-label">{{ $t('admin.weather.cacheMiss') }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value" style="color:#409eff">{{ stats.cacheHitRate || '0%' }}</div>
          <div class="stat-label">{{ $t('admin.weather.cacheHitRate') }}</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- Config Info -->
    <el-card style="margin-bottom:24px">
      <template #header><span style="font-weight:700">{{ $t('admin.weather.configInfo') }}</span></template>
      <el-descriptions :column="2" border>
        <el-descriptions-item :label="$t('admin.weather.config.service')">{{ $t('admin.weather.config.serviceValue') }}</el-descriptions-item>
        <el-descriptions-item :label="$t('admin.weather.config.version')">{{ $t('admin.weather.config.versionValue') }}</el-descriptions-item>
        <el-descriptions-item :label="$t('admin.weather.config.strategy')">{{ $t('admin.weather.config.strategyValue') }}</el-descriptions-item>
        <el-descriptions-item :label="$t('admin.weather.config.ttl')">{{ stats.cacheTtlHours || 6 }} {{ $t('common.hours') }}</el-descriptions-item>
        <el-descriptions-item :label="$t('admin.weather.config.cacheSize')">{{ stats.cacheSize || 0 }}</el-descriptions-item>
        <el-descriptions-item :label="$t('admin.weather.config.apiKey')">a1b2c3...</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <!-- Supported Cities -->
    <el-card style="margin-bottom:24px">
      <template #header><span style="font-weight:700">{{ $t('admin.weather.cityMapping') }}</span></template>
      <div class="city-tags">
        <el-tag v-for="city in stats.supportedCities || []" :key="city" style="margin:4px">{{ city }}</el-tag>
      </div>
      <div style="margin-top:12px;color:#999;font-size:12px">
        {{ $t('admin.weather.cityMappingDesc', { count: (stats.supportedCities || []).length }) }}
      </div>
    </el-card>

    <!-- Weather Test -->
    <el-card>
      <template #header><span style="font-weight:700">{{ $t('admin.weather.testTitle') }}</span></template>
      <div style="display:flex;gap:12px;align-items:center;margin-bottom:16px">
        <el-input v-model="testCity" :placeholder="$t('admin.weather.testCityPlaceholder')" style="width:200px" />
        <el-button type="primary" @click="testWeather" :loading="testing">{{ $t('admin.weather.testBtn') }}</el-button>
      </div>
      <div v-if="testResult" class="test-result">
        <el-descriptions :column="2" border size="small" :title="$t('admin.weather.testRealtime')">
          <el-descriptions-item :label="$t('admin.weather.test.city')">{{ testResult.current?.city }}</el-descriptions-item>
          <el-descriptions-item :label="$t('admin.weather.test.temp')">{{ testResult.current?.temp }}°C</el-descriptions-item>
          <el-descriptions-item :label="$t('admin.weather.test.weather')">{{ testResult.current?.text }}</el-descriptions-item>
          <el-descriptions-item :label="$t('admin.weather.test.feelsLike')">{{ testResult.current?.feelsLike }}°C</el-descriptions-item>
          <el-descriptions-item :label="$t('admin.weather.test.wind')">{{ testResult.current?.windDir }} {{ testResult.current?.windScale }}{{ $t('common.level') }}</el-descriptions-item>
          <el-descriptions-item :label="$t('admin.weather.test.humidity')">{{ testResult.current?.humidity }}%</el-descriptions-item>
          <el-descriptions-item :label="$t('admin.weather.test.source')">{{ testResult.current?.mock ? $t('admin.weather.test.mock') : $t('admin.weather.test.live') }}</el-descriptions-item>
        </el-descriptions>
        <div style="margin-top:16px" v-if="testResult.air">
          <el-descriptions :column="3" border size="small" :title="$t('admin.weather.test.airQuality')">
            <el-descriptions-item label="AQI">{{ testResult.air.aqi }}</el-descriptions-item>
            <el-descriptions-item :label="$t('common.level')">{{ testResult.air.category }}</el-descriptions-item>
            <el-descriptions-item label="PM2.5">{{ testResult.air.pm2p5 }}</el-descriptions-item>
          </el-descriptions>
        </div>
        <div style="margin-top:16px" v-if="testResult.forecast && testResult.forecast.length">
          <h4 style="margin-bottom:8px">{{ $t('admin.weather.test.forecast') }}</h4>
          <el-table :data="testResult.forecast" border size="small">
            <el-table-column prop="date" :label="$t('common.date')" width="120" />
            <el-table-column prop="textDay" :label="$t('admin.weather.test.daytime')" width="80" />
            <el-table-column prop="textNight" :label="$t('admin.weather.test.nighttime')" width="80" />
            <el-table-column :label="$t('admin.weather.test.temp')">
              <template #default="{ row }">{{ row.tempMin }}° ~ {{ row.tempMax }}°</template>
            </el-table-column>
            <el-table-column :label="$t('admin.weather.test.wind')">
              <template #default="{ row }">{{ row.windDirDay }} {{ row.windScaleDay }}{{ $t('common.level') }}</template>
            </el-table-column>
            <el-table-column prop="humidity" :label="$t('admin.weather.test.humidity')" width="80">
              <template #default="{ row }">{{ row.humidity }}%</template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { weather } from '../../api/modules'

const { t } = useI18n()
const stats = ref({})
const testCity = ref('')
const testResult = ref(null)
const testing = ref(false)
const clearing = ref(false)

onMounted(loadStats)

async function loadStats() {
  const res = await weather.stats()
  stats.value = res.data
}

async function testWeather() {
  if (!testCity.value) return ElMessage.warning(t('admin.weather.cityRequired'))
  testing.value = true
  try {
    const res = await weather.full(testCity.value)
    testResult.value = res.data
    loadStats()
  } catch (e) {
    ElMessage.error(t('admin.weather.testFailed'))
  } finally {
    testing.value = false
  }
}

async function clearCache() {
  clearing.value = true
  try {
    await weather.clearCache()
    ElMessage.success(t('admin.weather.cacheCleared'))
    loadStats()
  } finally {
    clearing.value = false
  }
}
</script>

<style scoped>
.stat-card { text-align: center; }
.stat-value { font-size: 32px; font-weight: 700; margin-bottom: 8px; }
.stat-label { font-size: 13px; color: #909399; }
.city-tags { display: flex; flex-wrap: wrap; }
.test-result { padding: 12px; background: #f9f9f9; border-radius: 8px; }
</style>
