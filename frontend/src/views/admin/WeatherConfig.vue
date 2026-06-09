<template>
  <div>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:20px">
      <h2 style="margin:0">天气配置</h2>
      <el-button type="danger" @click="clearCache" :loading="clearing">清除缓存</el-button>
    </div>

    <!-- Stats Cards -->
    <el-row :gutter="16" style="margin-bottom:24px">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value">{{ stats.apiCallCount || 0 }}</div>
          <div class="stat-label">API调用次数</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value" style="color:#67c23a">{{ stats.cacheHitCount || 0 }}</div>
          <div class="stat-label">缓存命中</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value" style="color:#f56c6c">{{ stats.cacheMissCount || 0 }}</div>
          <div class="stat-label">缓存未命中</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-value" style="color:#409eff">{{ stats.cacheHitRate || '0%' }}</div>
          <div class="stat-label">缓存命中率</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- Config Info -->
    <el-card style="margin-bottom:24px">
      <template #header><span style="font-weight:700">配置信息</span></template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="API服务">和风天气 (QWeather)</el-descriptions-item>
        <el-descriptions-item label="API版本">v7 (DevAPI)</el-descriptions-item>
        <el-descriptions-item label="缓存策略">内存缓存 (ConcurrentHashMap)</el-descriptions-item>
        <el-descriptions-item label="缓存TTL">{{ stats.cacheTtlHours || 6 }} 小时</el-descriptions-item>
        <el-descriptions-item label="当前缓存数量">{{ stats.cacheSize || 0 }} 条</el-descriptions-item>
        <el-descriptions-item label="API Key">a1b2c3...（测试Key）</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <!-- Supported Cities -->
    <el-card style="margin-bottom:24px">
      <template #header><span style="font-weight:700">城市ID映射表</span></template>
      <div class="city-tags">
        <el-tag v-for="city in stats.supportedCities || []" :key="city" style="margin:4px">{{ city }}</el-tag>
      </div>
      <div style="margin-top:12px;color:#999;font-size:12px">
        共 {{ (stats.supportedCities || []).length }} 个城市已配置和风城市ID映射，未映射城市将使用模拟数据。
      </div>
    </el-card>

    <!-- Weather Test -->
    <el-card>
      <template #header><span style="font-weight:700">天气查询测试</span></template>
      <div style="display:flex;gap:12px;align-items:center;margin-bottom:16px">
        <el-input v-model="testCity" placeholder="输入城市名" style="width:200px" />
        <el-button type="primary" @click="testWeather" :loading="testing">查询天气</el-button>
      </div>
      <div v-if="testResult" class="test-result">
        <el-descriptions :column="2" border size="small" title="实时天气">
          <el-descriptions-item label="城市">{{ testResult.current?.city }}</el-descriptions-item>
          <el-descriptions-item label="温度">{{ testResult.current?.temp }}°C</el-descriptions-item>
          <el-descriptions-item label="天气">{{ testResult.current?.text }}</el-descriptions-item>
          <el-descriptions-item label="体感温度">{{ testResult.current?.feelsLike }}°C</el-descriptions-item>
          <el-descriptions-item label="风向风力">{{ testResult.current?.windDir }} {{ testResult.current?.windScale }}级</el-descriptions-item>
          <el-descriptions-item label="湿度">{{ testResult.current?.humidity }}%</el-descriptions-item>
          <el-descriptions-item label="数据来源">{{ testResult.current?.mock ? '模拟数据' : 'API实时' }}</el-descriptions-item>
        </el-descriptions>
        <div style="margin-top:16px" v-if="testResult.air">
          <el-descriptions :column="3" border size="small" title="空气质量">
            <el-descriptions-item label="AQI">{{ testResult.air.aqi }}</el-descriptions-item>
            <el-descriptions-item label="等级">{{ testResult.air.category }}</el-descriptions-item>
            <el-descriptions-item label="PM2.5">{{ testResult.air.pm2p5 }}</el-descriptions-item>
          </el-descriptions>
        </div>
        <div style="margin-top:16px" v-if="testResult.forecast && testResult.forecast.length">
          <h4 style="margin-bottom:8px">未来3天预报</h4>
          <el-table :data="testResult.forecast" border size="small">
            <el-table-column prop="date" label="日期" width="120" />
            <el-table-column prop="textDay" label="白天" width="80" />
            <el-table-column prop="textNight" label="夜间" width="80" />
            <el-table-column label="温度">
              <template #default="{ row }">{{ row.tempMin }}° ~ {{ row.tempMax }}°</template>
            </el-table-column>
            <el-table-column label="风向风力">
              <template #default="{ row }">{{ row.windDirDay }} {{ row.windScaleDay }}级</template>
            </el-table-column>
            <el-table-column prop="humidity" label="湿度" width="80">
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
import { ElMessage } from 'element-plus'
import { weather } from '../../api/modules'

const stats = ref({})
const testCity = ref('北京')
const testResult = ref(null)
const testing = ref(false)
const clearing = ref(false)

onMounted(loadStats)

async function loadStats() {
  const res = await weather.stats()
  stats.value = res.data
}

async function testWeather() {
  if (!testCity.value) return ElMessage.warning('请输入城市名')
  testing.value = true
  try {
    const res = await weather.full(testCity.value)
    testResult.value = res.data
    loadStats()
  } catch (e) {
    ElMessage.error('查询失败')
  } finally {
    testing.value = false
  }
}

async function clearCache() {
  clearing.value = true
  try {
    await weather.clearCache()
    ElMessage.success('缓存已清除')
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
