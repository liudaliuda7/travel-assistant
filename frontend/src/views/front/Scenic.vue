<template>
  <div>
    <div class="page-hero" style="background:linear-gradient(135deg,#3A5F4B 0%,#5A8A6B 60%,#7BA98A 100%)">
      <div class="hero-content">
        <div class="hero-title">{{ $t('scenic.title') }}</div>
        <div class="hero-sub">EXPLORE · WONDER · NATURE</div>
        <div class="hero-search">
          <el-input v-model="q.keyword" :placeholder="$t('scenic.namePlaceholder')" clearable @keyup.enter="load(1)" />
          <el-button type="primary" @click="load(1)">{{ $t('common.query') }}</el-button>
        </div>
      </div>
    </div>
    <div class="page-container">
      <div class="filter-bar">
        <span class="filter-label">{{ $t('common.filter') }}</span>
        <el-select v-model="q.typeId" clearable :placeholder="$t('common.type')" @change="load(1)">
          <el-option v-for="t in types" :key="t.id" :label="t.name" :value="t.id" />
        </el-select>
        <el-input v-model="q.city" :placeholder="$t('scenic.cityPlaceholder')" clearable class="filter-city" @keyup.enter="load(1)" />
        <div class="filter-spacer"></div>
        <el-button text @click="reset">{{ $t('common.reset') }}</el-button>
      </div>
      <div class="card-grid">
        <div class="card" v-for="s in list" :key="s.id" @click="$router.push('/front/scenic/'+s.id)">
          <img class="card-cover" :src="s.cover" />
          <div class="card-body">
            <div class="card-divider"></div>
            <div class="card-title">{{ s.name }}</div>
            <div class="card-meta">{{ s.city }} · {{ s.level }} · {{ s.typeName }}</div>
            <div class="price-row">
              <span class="price">¥<span v-count-up="s.ticketPrice">{{ s.ticketPrice }}</span></span> {{ $t('common.startingFrom') }} ·
              ⭐ <span v-count-up="stats[s.id]?.avgRating ?? s.rating">{{ stats[s.id]?.avgRating ?? s.rating }}</span> ·
              <span><span v-count-up="stats[s.id]?.count ?? 0">{{ stats[s.id]?.count ?? 0 }}</span>{{ $t('common.reviews') }}</span>
            </div>
          </div>
        </div>
      </div>
      <div class="pager-wrap">
        <span class="pager-count">{{ $t('common.totalRecords', { total }) }}</span>
        <el-pagination layout="prev, pager, next" :total="total" :page-size="q.size" :current-page="q.page" @current-change="p => load(p)" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { pub } from '../../api/modules'

const route = useRoute()
const types = ref([])
const list = ref([])
const total = ref(0)
const stats = ref({})
const q = reactive({ keyword: '', typeId: null, city: '', page: 1, size: 12 })

async function load(page) {
  q.page = page
  const res = await pub.scenicList({ ...q })
  list.value = res.data.records
  total.value = res.data.total
  loadStats(res.data.records)
}

async function loadStats(records) {
  const map = {}
  await Promise.all(records.map(async (s) => {
    try {
      const r = await pub.scenicCommentStats(s.id)
      map[s.id] = r.data
    } catch (e) { map[s.id] = { count: 0, avgRating: s.rating } }
  }))
  stats.value = map
}

function reset() {
  q.keyword = ''; q.typeId = null; q.city = ''
  load(1)
}
onMounted(async () => {
  types.value = (await pub.scenicTypes()).data
  if (route.query.keyword) q.keyword = route.query.keyword
  load(1)
})
watch(() => route.query.keyword, v => { if (v !== undefined) { q.keyword = v; load(1) } })
</script>
