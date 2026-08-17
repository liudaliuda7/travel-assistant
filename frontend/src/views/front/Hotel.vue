<template>
  <div>
    <div class="page-hero" style="background:linear-gradient(135deg,#2E4A63 0%,#4A6E8F 60%,#6D8CA6 100%)">
      <div class="hero-content">
        <div class="hero-title">{{ $t('hotel.title') }}</div>
        <div class="hero-sub">STAY · RELAX · RETREAT</div>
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
        <el-select v-model="q.star" clearable :placeholder="$t('common.star')" @change="load(1)">
          <el-option :label="$t('hotel.star3')" :value="3" />
          <el-option :label="$t('hotel.star4')" :value="4" />
          <el-option :label="$t('hotel.star5')" :value="5" />
        </el-select>
        <div class="filter-spacer"></div>
        <el-button text @click="reset">{{ $t('common.reset') }}</el-button>
      </div>
      <div class="card-grid">
        <div class="card" v-for="h in list" :key="h.id" @click="$router.push('/front/hotel/'+h.id)">
          <img class="card-cover" :src="h.cover" />
          <div class="card-body">
            <div class="card-divider"></div>
            <div class="card-title">{{ h.name }}</div>
            <div class="card-meta">{{ h.city }} · {{ h.star }}{{ $t('common.star') }}</div>
            <div class="price-row"><span class="price">¥<span v-count-up="h.price">{{ h.price }}</span></span> {{ $t('common.perNight') }} · ⭐ <span v-count-up="h.rating">{{ h.rating }}</span></div>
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
const q = reactive({ keyword: '', city: '', star: null, page: 1, size: 12 })
async function load(p) { q.page = p; const r = await pub.hotelList({...q}); list.value = r.data.records; total.value = r.data.total }
function reset() { q.keyword = ''; q.city = ''; q.star = null; load(1) }
onMounted(() => load(1))
</script>
