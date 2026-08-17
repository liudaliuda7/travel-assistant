<template>
  <div>
    <div class="page-hero" style="background:linear-gradient(135deg,#1D3A2A 0%,#2F6B4F 60%,#4A8A66 100%)">
      <div class="hero-content">
        <div class="hero-title">{{ $t('route.title') }}</div>
        <div class="hero-sub">WANDER · EXPLORE · ROAM</div>
        <div class="hero-search">
          <el-input v-model="q.keyword" :placeholder="$t('common.searchPlaceholder')" clearable @keyup.enter="load(1)" />
          <el-button type="primary" @click="load(1)">{{ $t('common.query') }}</el-button>
        </div>
      </div>
    </div>
    <div class="page-container">
      <div class="filter-bar">
        <span class="filter-label">{{ $t('common.filter') }}</span>
        <el-input v-model="q.city" :placeholder="$t('common.city')" clearable class="filter-city" @keyup.enter="load(1)" />
        <div class="filter-spacer"></div>
        <el-button text @click="reset">{{ $t('common.reset') }}</el-button>
      </div>
      <div class="card-grid">
        <div class="card" v-for="r in list" :key="r.id" @click="$router.push('/front/route/'+r.id)">
          <img class="card-cover" :src="r.cover" />
          <div class="card-body">
            <div class="card-divider"></div>
            <div class="card-title">{{ r.title }}</div>
            <div class="card-meta">{{ r.city }} · {{ r.days }}{{ $t('common.dayUnit') }}</div>
            <div class="price-row"><span class="price">¥<span v-count-up="r.price">{{ r.price }}</span></span> {{ $t('common.startingFrom') }} · ⭐ <span v-count-up="r.rating">{{ r.rating }}</span></div>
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
import { reactive, ref, onMounted } from 'vue'
import { pub } from '../../api/modules'
const list = ref([]); const total = ref(0)
const q = reactive({ keyword: '', city: '', page: 1, size: 12 })
async function load(p) { q.page = p; const r = await pub.routeList({...q}); list.value = r.data.records; total.value = r.data.total }
function reset() { q.keyword = ''; q.city = ''; load(1) }
onMounted(() => load(1))
</script>
