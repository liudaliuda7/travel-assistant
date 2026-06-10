<template>
  <div class="page-container">
    <div class="section-title">{{ $t('route.title') }}</div>
    <el-card>
      <el-form inline>
        <el-form-item :label="$t('common.search')">
          <el-input v-model="q.keyword" clearable @keyup.enter="load(1)" />
        </el-form-item>
        <el-form-item :label="$t('common.city')">
          <el-input v-model="q.city" clearable />
        </el-form-item>
        <el-button type="primary" @click="load(1)">{{ $t('common.query') }}</el-button>
      </el-form>
    </el-card>
    <div class="card-grid" style="margin-top:16px">
      <div class="card" v-for="r in list" :key="r.id" @click="$router.push('/front/route/'+r.id)">
        <img class="card-cover" :src="r.cover" />
        <div class="card-body">
          <div class="card-title">{{ r.title }}</div>
          <div class="card-meta">{{ r.city }} · {{ r.days }}{{ $t('common.dayUnit') }}</div>
          <div><span class="price">¥{{ r.price }}</span> {{ $t('common.startingFrom') }} · ⭐ {{ r.rating }}</div>
        </div>
      </div>
    </div>
    <div style="text-align:center;margin:24px 0">
      <el-pagination layout="prev, pager, next" :total="total" :page-size="q.size" :current-page="q.page" @current-change="p => load(p)" />
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { pub } from '../../api/modules'
const list = ref([]); const total = ref(0)
const q = reactive({ keyword: '', city: '', page: 1, size: 12 })
async function load(p) { q.page = p; const r = await pub.routeList({...q}); list.value = r.data.records; total.value = r.data.total }
onMounted(() => load(1))
</script>
