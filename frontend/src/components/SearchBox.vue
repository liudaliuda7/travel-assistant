<template>
  <div class="search-box" v-click-outside="closeDropdown">
    <el-input
      v-model="keyword"
      :placeholder="$t('search.placeholder')"
      size="large"
      @input="onInput"
      @keyup.enter="doSearch"
      @focus="showDropdown = true"
    >
      <template #append>
        <el-button @click="doSearch">{{ $t('common.search') }}</el-button>
      </template>
    </el-input>
    <div class="search-dropdown" v-if="showDropdown && (hotWords.length || history.length || suggestions.length)">
      <div v-if="suggestions.length" class="dropdown-section">
        <div class="dropdown-item" v-for="item in suggestions" :key="item.type + '_' + item.id" @click="goSuggest(item)">
          <el-tag size="small" :type="typeTagColor(item.type)" class="suggest-tag">{{ typeLabel(item.type) }}</el-tag>
          <span>{{ item.text }}</span>
        </div>
      </div>
      <div v-if="!suggestions.length && history.length" class="dropdown-section">
        <div class="dropdown-header">
          <span>{{ $t('search.suggest.history') }}</span>
          <el-button text size="small" @click.stop="clearHistory">{{ $t('search.suggest.clear') }}</el-button>
        </div>
        <div class="dropdown-item" v-for="h in history" :key="h" @click="selectKeyword(h)">
          <span class="history-icon">🕒</span>
          <span>{{ h }}</span>
        </div>
      </div>
      <div v-if="!suggestions.length && hotWords.length" class="dropdown-section">
        <div class="dropdown-header">{{ $t('search.suggest.hot') }}</div>
        <div class="hot-tags">
          <el-tag
            v-for="(w, idx) in hotWords"
            :key="w.keyword"
            :type="idx < 3 ? 'danger' : 'info'"
            size="small"
            class="hot-tag"
            @click="selectKeyword(w.keyword)"
          >{{ w.keyword }}</el-tag>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { pub } from '../api/modules'

const { t } = useI18n()
const router = useRouter()
const keyword = ref('')
const showDropdown = ref(false)
const suggestions = ref([])
const hotWords = ref([])
const history = ref([])

let debounceTimer = null

const HISTORY_KEY = 'search_history'

onMounted(() => {
  loadHistory()
  loadHotWords()
})

function loadHistory() {
  try {
    const stored = localStorage.getItem(HISTORY_KEY)
    history.value = stored ? JSON.parse(stored) : []
  } catch { history.value = [] }
}

function saveHistory(kw) {
  if (!kw) return
  history.value = [kw, ...history.value.filter(h => h !== kw)].slice(0, 10)
  localStorage.setItem(HISTORY_KEY, JSON.stringify(history.value))
}

function clearHistory() {
  history.value = []
  localStorage.removeItem(HISTORY_KEY)
}

async function loadHotWords() {
  try {
    const res = await pub.searchHot({ limit: 10 })
    hotWords.value = res.data || []
  } catch { hotWords.value = [] }
}

function onInput() {
  if (debounceTimer) clearTimeout(debounceTimer)
  debounceTimer = setTimeout(async () => {
    if (keyword.value.trim().length > 0) {
      try {
        const res = await pub.searchSuggest({ keyword: keyword.value.trim(), limit: 8 })
        suggestions.value = res.data || []
      } catch { suggestions.value = [] }
    } else {
      suggestions.value = []
    }
  }, 300)
}

function doSearch() {
  if (!keyword.value.trim()) return
  saveHistory(keyword.value.trim())
  showDropdown.value = false
  router.push({ path: '/front/search', query: { keyword: keyword.value.trim() } })
}

function selectKeyword(kw) {
  keyword.value = kw
  doSearch()
}

function goSuggest(item) {
  saveHistory(item.text)
  showDropdown.value = false
  const typeRoutes = { SCENIC: '/front/scenic/', HOTEL: '/front/hotel/', FOOD: '/front/food', NOTE: '/front/note/' }
  const base = typeRoutes[item.type] || '/front/search?keyword='
  if (item.type === 'FOOD') {
    router.push('/front/food')
  } else {
    router.push(base + item.id)
  }
}

function closeDropdown() {
  showDropdown.value = false
}

function typeLabel(type) {
  const labels = { SCENIC: t('search.filter.scenic'), HOTEL: t('search.filter.hotel'), FOOD: t('search.filter.food'), NOTE: t('search.filter.note') }
  return labels[type] || type
}

function typeTagColor(type) {
  const colors = { SCENIC: 'success', HOTEL: '', FOOD: 'warning', NOTE: 'info' }
  return colors[type] || ''
}

const vClickOutside = {
  mounted(el, binding) {
    el.__clickOutside = (e) => {
      if (!el.contains(e.target)) binding.value()
    }
    document.addEventListener('click', el.__clickOutside)
  },
  unmounted(el) {
    document.removeEventListener('click', el.__clickOutside)
  }
}
</script>

<style scoped>
.search-box { position: relative; width: 520px; }
.search-dropdown {
  position: absolute; top: 100%; left: 0; right: 0; z-index: 1000;
  background: #fff; border-radius: 8px; box-shadow: 0 4px 20px rgba(0,0,0,0.12);
  margin-top: 4px; padding: 12px 0; max-height: 400px; overflow-y: auto;
  color: #303133;
}
.dropdown-section { padding: 0 12px; }
.dropdown-section + .dropdown-section { border-top: 1px solid #f0f0f0; margin-top: 8px; padding-top: 8px; }
.dropdown-header { display: flex; justify-content: space-between; align-items: center; padding: 4px 4px 8px; font-size: 12px; color: #999; }
.dropdown-item {
  display: flex; align-items: center; gap: 8px; padding: 8px 4px;
  cursor: pointer; border-radius: 4px; font-size: 14px; color: #303133;
}
.dropdown-item:hover { background: #f5f7fa; }
.history-icon { font-size: 12px; }
.suggest-tag { flex-shrink: 0; }
.hot-tags { display: flex; flex-wrap: wrap; gap: 8px; padding: 4px; }
.hot-tag { cursor: pointer; }
</style>
