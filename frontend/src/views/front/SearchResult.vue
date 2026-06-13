<template>
  <div class="page-container search-page">
    <div class="search-header">
      <el-input v-model="keyword" :placeholder="$t('search.placeholder')" size="large" style="max-width: 600px" @keyup.enter="doSearch">
        <template #append>
          <el-button @click="doSearch">{{ $t('common.search') }}</el-button>
        </template>
      </el-input>
    </div>

    <div class="search-body">
      <div class="filter-sidebar">
        <el-card shadow="never">
          <div class="filter-title">{{ $t('search.filter.type') }}</div>
          <el-checkbox-group v-model="filters.types" @change="doSearch">
            <el-checkbox label="SCENIC">{{ $t('search.filter.scenic') }}</el-checkbox>
            <el-checkbox label="HOTEL">{{ $t('search.filter.hotel') }}</el-checkbox>
            <el-checkbox label="FOOD">{{ $t('search.filter.food') }}</el-checkbox>
            <el-checkbox label="NOTE">{{ $t('search.filter.note') }}</el-checkbox>
            <el-checkbox label="COMMENT">{{ $t('search.filter.comment') }}</el-checkbox>
          </el-checkbox-group>

          <div class="filter-title" style="margin-top:16px">{{ $t('search.filter.city') }}</div>
          <el-select v-model="filters.city" :placeholder="$t('search.filter.city')" clearable style="width:100%" @change="doSearch">
            <el-option v-for="c in cities" :key="c" :label="c" :value="c" />
          </el-select>

          <div class="filter-title" style="margin-top:16px">{{ $t('search.filter.priceRange') }}</div>
          <div style="display:flex;gap:8px;align-items:center">
            <el-input-number v-model="filters.minPrice" :min="0" :step="50" controls-position="right" size="small" style="width:100px" :placeholder="$t('search.filter.minPrice')" />
            <span>-</span>
            <el-input-number v-model="filters.maxPrice" :min="0" :step="50" controls-position="right" size="small" style="width:100px" :placeholder="$t('search.filter.maxPrice')" />
          </div>
          <el-button size="small" style="margin-top:8px" @click="doSearch">{{ $t('common.search') }}</el-button>
        </el-card>
      </div>

      <div class="result-main">
        <div class="result-toolbar">
          <span class="result-count">{{ $t('search.resultCount', { count: total }) }}</span>
          <el-radio-group v-model="filters.sortBy" size="small" @change="doSearch">
            <el-radio-button label="default">{{ $t('search.sort.default') }}</el-radio-button>
            <el-radio-button label="rating">{{ $t('search.sort.rating') }}</el-radio-button>
            <el-radio-button label="price_asc">{{ $t('search.sort.price_asc') }}</el-radio-button>
            <el-radio-button label="price_desc">{{ $t('search.sort.price_desc') }}</el-radio-button>
          </el-radio-group>
        </div>

        <div v-if="loading" style="text-align:center;padding:40px">
          <el-icon class="is-loading" :size="32"><Loading /></el-icon>
        </div>

        <div v-else-if="results.length" class="result-list">
          <div class="result-card" v-for="item in results" :key="item.type + '_' + item.id" @click="goDetail(item)">
            <img class="result-cover" :src="item.cover" @error="e => e.target.src='https://placehold.co/300x200?text=Travel'" />
            <div class="result-info">
              <div class="result-name">
                <el-tag size="small" :type="typeColor(item.type)" style="margin-right:8px">{{ typeLabel(item.type) }}</el-tag>
                <span v-html="item.name"></span>
              </div>
              <div class="result-meta">
                <span v-if="item.city">{{ item.city }}</span>
                <span v-if="item.rating"> · ⭐ {{ item.rating }}</span>
                <span v-if="item.extra && item.extra.level"> · {{ item.extra.level }}</span>
                <span v-if="item.extra && item.extra.star"> · {{ item.extra.star }}{{ $t('common.star') }}</span>
              </div>
              <div class="result-desc" v-if="item.description" v-html="item.description"></div>
              <div class="result-price" v-if="item.price">¥{{ item.price }}</div>
            </div>
          </div>
        </div>

        <el-empty v-else :description="$t('search.noResult')">
          <template #default>
            <p style="color:#999">{{ $t('search.noResult.hint') }}</p>
          </template>
        </el-empty>

        <div class="pagination-wrap" v-if="total > pageSize">
          <el-pagination
            v-model:current-page="page"
            :page-size="pageSize"
            :total="total"
            layout="prev, pager, next"
            @current-change="doSearch"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { Loading } from '@element-plus/icons-vue'
import { pub } from '../../api/modules'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()

const keyword = ref('')
const results = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 12
const loading = ref(false)
const cities = ref([])
const filters = reactive({
  types: [],
  city: '',
  minPrice: undefined,
  maxPrice: undefined,
  sortBy: 'default'
})

onMounted(() => {
  if (route.query.keyword) {
    keyword.value = route.query.keyword
    doSearch()
  }
})

watch(() => route.query.keyword, (val) => {
  if (val && val !== keyword.value) {
    keyword.value = val
    page.value = 1
    doSearch()
  }
})

async function doSearch() {
  if (!keyword.value.trim()) return
  loading.value = true
  try {
    const params = {
      keyword: keyword.value.trim(),
      page: page.value,
      size: pageSize,
      sortBy: filters.sortBy
    }
    if (filters.types.length) params.types = filters.types.join(',')
    if (filters.city) params.city = filters.city
    if (filters.minPrice != null) params.minPrice = filters.minPrice
    if (filters.maxPrice != null) params.maxPrice = filters.maxPrice

    const res = await pub.search(params)
    results.value = res.data.records || []
    total.value = res.data.total || 0
    cities.value = res.data.cities || []
  } catch (e) {
    results.value = []
    total.value = 0
  }
  loading.value = false
}

function goDetail(item) {
  const routes = { SCENIC: '/front/scenic/', HOTEL: '/front/hotel/', NOTE: '/front/note/' }
  if (item.type === 'FOOD') {
    router.push('/front/food')
  } else {
    router.push((routes[item.type] || '/front/scenic/') + item.id)
  }
}

function typeLabel(type) {
  const labels = { SCENIC: t('search.filter.scenic'), HOTEL: t('search.filter.hotel'), FOOD: t('search.filter.food'), NOTE: t('search.filter.note') }
  return labels[type] || type
}

function typeColor(type) {
  const colors = { SCENIC: 'success', HOTEL: '', FOOD: 'warning', NOTE: 'info' }
  return colors[type] || ''
}
</script>

<style scoped>
.search-page { padding: 20px; }
.search-header { margin-bottom: 20px; display: flex; justify-content: center; }
.search-body { display: flex; gap: 20px; }
.filter-sidebar { width: 240px; flex-shrink: 0; }
.filter-title { font-weight: 600; font-size: 14px; margin-bottom: 8px; color: #333; }
.result-main { flex: 1; min-width: 0; }
.result-toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.result-count { font-size: 14px; color: #666; }
.result-list { display: flex; flex-direction: column; gap: 12px; }
.result-card {
  display: flex; gap: 16px; padding: 16px; background: #fff; border-radius: 8px;
  box-shadow: 0 1px 6px rgba(0,0,0,0.06); cursor: pointer; transition: box-shadow 0.2s;
}
.result-card:hover { box-shadow: 0 4px 16px rgba(0,0,0,0.1); }
.result-cover { width: 180px; height: 120px; object-fit: cover; border-radius: 6px; flex-shrink: 0; }
.result-info { flex: 1; display: flex; flex-direction: column; gap: 6px; }
.result-name { font-size: 16px; font-weight: 600; color: #333; }
.result-meta { font-size: 13px; color: #999; }
.result-desc { font-size: 13px; color: #666; line-height: 1.5; overflow: hidden; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.result-price { font-size: 16px; color: #f56c6c; font-weight: 700; margin-top: auto; }
.pagination-wrap { margin-top: 20px; display: flex; justify-content: center; }
:deep(.hl) { color: #f56c6c; font-style: normal; font-weight: 600; }
</style>
