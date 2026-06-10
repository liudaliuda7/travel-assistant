<template>
  <div class="resource-library">
    <div class="library-tabs">
      <span v-for="tab in tabs" :key="tab.value"
            :class="['tab-item', { active: activeTab === tab.value }]"
            @click="activeTab = tab.value">{{ tab.label }}</span>
    </div>
    <div class="library-search">
      <el-input v-model="keyword" :placeholder="$t('common.searchPlaceholder')" size="small" clearable @input="onSearch" />
    </div>
    <div class="library-list" v-loading="loading">
      <ResourceCard v-for="item in list" :key="activeTab + '-' + item.id" :item="item" :type="activeTab" />
      <div v-if="!loading && list.length === 0" class="empty-tip">{{ $t('common.noData') }}</div>
    </div>
    <div class="library-pagination" v-if="total > pageSize">
      <el-pagination small layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="page" @current-change="loadData" />
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { pub } from '../../../api/modules'
import ResourceCard from './ResourceCard.vue'

const { t } = useI18n()

const tabs = [
  { label: t('common.type.scenic'), value: 'SCENIC' },
  { label: t('common.type.hotel'), value: 'HOTEL' },
  { label: t('common.type.food'), value: 'FOOD' }
]

const activeTab = ref('SCENIC')
const keyword = ref('')
const list = ref([])
const loading = ref(false)
const page = ref(1)
const total = ref(0)
const pageSize = 20

let searchTimer = null

async function loadData() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize, keyword: keyword.value }
    let res
    if (activeTab.value === 'SCENIC') {
      res = await pub.scenicList(params)
    } else if (activeTab.value === 'HOTEL') {
      res = await pub.hotelList(params)
    } else {
      res = await pub.foodList(params)
    }
    const data = res.data
    list.value = data.records || []
    total.value = data.total || 0
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function onSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    page.value = 1
    loadData()
  }, 300)
}

watch(activeTab, () => {
  keyword.value = ''
  page.value = 1
  loadData()
}, { immediate: true })
</script>

<style scoped>
.resource-library { display: flex; flex-direction: column; height: 100%; }
.library-tabs { display: flex; gap: 4px; padding: 8px; border-bottom: 1px solid #e4e7ed; }
.tab-item { padding: 4px 12px; border-radius: 4px; font-size: 13px; cursor: pointer; color: #666; }
.tab-item.active { background: #409eff; color: #fff; }
.library-search { padding: 8px; }
.library-list { flex: 1; overflow-y: auto; padding: 0 8px 8px; display: flex; flex-direction: column; gap: 6px; }
.library-pagination { padding: 8px; border-top: 1px solid #e4e7ed; display: flex; justify-content: center; }
.empty-tip { text-align: center; color: #999; font-size: 13px; padding: 20px 0; }
</style>
