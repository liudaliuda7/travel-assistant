<template>
  <div>
    <div class="page-hero" style="background:linear-gradient(135deg,#8A5A2B 0%,#B45309 100%)">
      <div class="hero-content">
        <div class="hero-title">{{ $t('food.title') }}</div>
        <div class="hero-sub">TASTE · LOCAL · FLAVOR</div>
        <div class="hero-search">
          <el-input v-model="q.keyword" :placeholder="$t('common.searchPlaceholder')" clearable @keyup.enter="load(1)" />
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
        <el-input v-model="q.city" :placeholder="$t('common.city')" clearable class="filter-city" @keyup.enter="load(1)" />
        <div class="filter-spacer"></div>
        <el-button text @click="reset">{{ $t('common.reset') }}</el-button>
      </div>
      <div class="card-grid">
        <div class="card" v-for="f in list" :key="f.id">
          <img class="card-cover" :src="f.cover" />
          <div class="card-body">
            <div class="card-divider"></div>
            <div class="card-title">{{ f.name }}</div>
            <div class="card-meta">{{ f.city }} · {{ f.typeName }}</div>
            <div class="price-row"><span class="price">¥<span v-count-up="f.price">{{ f.price }}</span></span></div>
            <div class="card-meta" style="margin-top:6px">{{ f.description }}</div>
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
const types = ref([]); const list = ref([]); const total = ref(0)
const q = reactive({ keyword: '', typeId: null, city: '', page: 1, size: 12 })
async function load(p) { q.page = p; const r = await pub.foodList({...q}); list.value = r.data.records; total.value = r.data.total }
function reset() { q.keyword = ''; q.typeId = null; q.city = ''; load(1) }
onMounted(async () => { types.value = (await pub.foodTypes()).data; load(1) })
</script>
