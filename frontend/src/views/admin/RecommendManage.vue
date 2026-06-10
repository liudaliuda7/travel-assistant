<template>
  <div>
    <el-tabs v-model="activeTab" @tab-change="loadData">
      <el-tab-pane :label="$t('admin.recommend.profilesTab')" name="profiles">
        <el-row :gutter="20">
          <el-col :span="8">
            <el-card>
              <template #header>{{ $t('admin.recommend.budgetDist') }}</template>
              <div class="chart-box">
                <div v-for="(val, key) in profileData.budgetDistribution" :key="key" class="bar-item">
                  <span class="bar-label">{{ budgetLabel(key) }}</span>
                  <div class="bar-track">
                    <div class="bar-fill budget-bar" :style="{ width: barWidth(val, profileData.totalProfiles) }"></div>
                  </div>
                  <span class="bar-val">{{ val }}{{ $t('admin.recommend.persons') }}</span>
                </div>
                <el-empty v-if="!profileData.budgetDistribution || Object.keys(profileData.budgetDistribution).length === 0" :image-size="50" />
              </div>
            </el-card>
          </el-col>
          <el-col :span="8">
            <el-card>
              <template #header>{{ $t('admin.recommend.styleDist') }}</template>
              <div class="chart-box">
                <div v-for="(val, key) in profileData.styleDistribution" :key="key" class="bar-item">
                  <span class="bar-label">{{ key }}</span>
                  <div class="bar-track">
                    <div class="bar-fill style-bar" :style="{ width: barWidth(val, profileData.totalProfiles) }"></div>
                  </div>
                  <span class="bar-val">{{ val }}{{ $t('admin.recommend.persons') }}</span>
                </div>
                <el-empty v-if="!profileData.styleDistribution || Object.keys(profileData.styleDistribution).length === 0" :image-size="50" />
              </div>
            </el-card>
          </el-col>
          <el-col :span="8">
            <el-card>
              <template #header>{{ $t('admin.recommend.cityTop') }}</template>
              <div class="chart-box">
                <div v-for="(val, key) in sortedCities" :key="key" class="bar-item">
                  <span class="bar-label">{{ key }}</span>
                  <div class="bar-track">
                    <div class="bar-fill city-bar" :style="{ width: barWidth(val, maxCityVal) }"></div>
                  </div>
                  <span class="bar-val">{{ val }}{{ $t('admin.recommend.persons') }}</span>
                </div>
                <el-empty v-if="!profileData.cityDistribution || Object.keys(profileData.cityDistribution).length === 0" :image-size="50" />
              </div>
            </el-card>
          </el-col>
        </el-row>
        <el-card style="margin-top:20px">
          <template #header>{{ $t('admin.recommend.profileOverview') }}</template>
          <el-descriptions :column="4" border>
            <el-descriptions-item :label="$t('admin.recommend.profiledUsers')">{{ profileData.totalProfiles || 0 }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-tab-pane>

      <el-tab-pane :label="$t('admin.recommend.statsTab')" name="stats">
        <el-row :gutter="16" style="margin-bottom:20px">
          <el-col :span="4">
            <el-statistic :title="$t('admin.recommend.totalBehaviors')" :value="statsData.totalBehaviors || 0" />
          </el-col>
          <el-col :span="4">
            <el-statistic :title="$t('admin.recommend.viewCount')" :value="statsData.viewCount || 0" />
          </el-col>
          <el-col :span="4">
            <el-statistic :title="$t('admin.recommend.favoriteCount')" :value="statsData.favoriteCount || 0" />
          </el-col>
          <el-col :span="4">
            <el-statistic :title="$t('admin.recommend.orderCount')" :value="statsData.orderCount || 0" />
          </el-col>
          <el-col :span="4">
            <el-statistic :title="$t('admin.recommend.dislikeCount')" :value="statsData.dislikeCount || 0" />
          </el-col>
          <el-col :span="4">
            <el-statistic :title="$t('admin.recommend.cachedRecs')" :value="statsData.cachedRecommendations || 0" />
          </el-col>
        </el-row>

        <el-row :gutter="16" style="margin-bottom:20px">
          <el-col :span="8">
            <el-card shadow="hover">
              <div class="rate-card">
                <div class="rate-value">{{ statsData.clickRate || 0 }}%</div>
                <div class="rate-label">{{ $t('admin.recommend.clickRate') }}</div>
                <div class="rate-desc">{{ $t('admin.recommend.clickRateDesc') }}</div>
              </div>
            </el-card>
          </el-col>
          <el-col :span="8">
            <el-card shadow="hover">
              <div class="rate-card">
                <div class="rate-value" style="color:#67c23a">{{ statsData.conversionRate || 0 }}%</div>
                <div class="rate-label">{{ $t('admin.recommend.conversionRate') }}</div>
                <div class="rate-desc">{{ $t('admin.recommend.conversionDesc') }}</div>
              </div>
            </el-card>
          </el-col>
          <el-col :span="8">
            <el-card shadow="hover">
              <div class="rate-card">
                <div class="rate-value" style="color:#e6a23c">{{ statsData.favoriteRate || 0 }}%</div>
                <div class="rate-label">{{ $t('admin.recommend.favoriteRate') }}</div>
                <div class="rate-desc">{{ $t('admin.recommend.favoriteDesc') }}</div>
              </div>
            </el-card>
          </el-col>
        </el-row>

        <el-card>
          <template #header>
            <div style="display:flex;justify-content:space-between;align-items:center">
              <span>{{ $t('admin.recommend.dailyTrend') }}</span>
              <el-radio-group v-model="period" size="small" @change="loadStats">
                <el-radio-button value="day">{{ $t('admin.recommend.today') }}</el-radio-button>
                <el-radio-button value="week">{{ $t('admin.recommend.week') }}</el-radio-button>
                <el-radio-button value="month">{{ $t('admin.recommend.month') }}</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <el-table :data="dailyTrendData" stripe style="width:100%">
            <el-table-column prop="date" :label="$t('common.date')" width="140" />
            <el-table-column prop="views" :label="$t('admin.recommend.viewCount')" />
            <el-table-column prop="orders" :label="$t('admin.recommend.orderCount')" />
            <el-table-column :label="$t('admin.recommend.conversionRate')">
              <template #default="{ row }">
                {{ row.views > 0 ? (row.orders * 100 / row.views).toFixed(1) : 0 }}%
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { admin } from '../../api/modules'

const { t } = useI18n()
const activeTab = ref('profiles')
const period = ref('month')
const profileData = ref({})
const statsData = ref({})

onMounted(() => { loadData() })

async function loadData() {
  if (activeTab.value === 'profiles') {
    await loadProfiles()
  } else {
    await loadStats()
  }
}

async function loadProfiles() {
  const res = await admin.analytics.userProfiles()
  profileData.value = res.data || {}
}

async function loadStats() {
  const res = await admin.analytics.recommendStats({ period: period.value })
  statsData.value = res.data || {}
}

const sortedCities = computed(() => {
  const cities = profileData.value.cityDistribution || {}
  return Object.fromEntries(
    Object.entries(cities).sort((a, b) => b[1] - a[1]).slice(0, 10)
  )
})

const maxCityVal = computed(() => {
  const cities = profileData.value.cityDistribution || {}
  return Math.max(...Object.values(cities), 1)
})

const dailyTrendData = computed(() => {
  const views = statsData.value.dailyViews || {}
  const orders = statsData.value.dailyOrders || {}
  const allDates = new Set([...Object.keys(views), ...Object.keys(orders)])
  return [...allDates].sort().map(date => ({
    date,
    views: views[date] || 0,
    orders: orders[date] || 0
  }))
})

function budgetLabel(key) {
  const map = {
    LOW: t('admin.recommend.budget.low'),
    MEDIUM: t('admin.recommend.budget.medium'),
    HIGH: t('admin.recommend.budget.high'),
    LUXURY: t('admin.recommend.budget.luxury'),
    UNKNOWN: t('admin.recommend.budget.unknown')
  }
  return map[key] || key
}

function barWidth(val, total) {
  if (!total || total === 0) return '0%'
  return Math.min(100, (val / total) * 100) + '%'
}
</script>

<style scoped>
.chart-box { min-height: 160px; }
.bar-item { display: flex; align-items: center; margin-bottom: 12px; gap: 8px; }
.bar-label { width: 90px; font-size: 13px; color: #666; text-align: right; flex-shrink: 0; }
.bar-track { flex: 1; height: 20px; background: #f0f2f5; border-radius: 4px; overflow: hidden; }
.bar-fill { height: 100%; border-radius: 4px; transition: width 0.5s; }
.budget-bar { background: linear-gradient(90deg, #409eff, #67c23a); }
.style-bar { background: linear-gradient(90deg, #e6a23c, #f56c6c); }
.city-bar { background: linear-gradient(90deg, #909399, #409eff); }
.bar-val { width: 50px; font-size: 12px; color: #999; }

.rate-card { text-align: center; padding: 16px 0; }
.rate-value { font-size: 32px; font-weight: 700; color: #409eff; }
.rate-label { font-size: 14px; color: #333; margin-top: 6px; font-weight: 600; }
.rate-desc { font-size: 12px; color: #999; margin-top: 4px; }
</style>
