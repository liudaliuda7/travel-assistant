<template>
  <div class="page-container">
    <div class="section-title">{{ $t('hotel.title') }}</div>
    <el-card>
      <el-form inline>
        <el-form-item :label="$t('common.search')">
          <el-input v-model="q.keyword" clearable style="width:200px" @keyup.enter="load(1)" />
        </el-form-item>
        <el-form-item :label="$t('common.city')">
          <el-input v-model="q.city" clearable style="width:140px" />
        </el-form-item>
        <el-form-item :label="$t('hotel.starLevel')">
          <el-select v-model="q.star" clearable :placeholder="$t('common.all')" style="width:120px">
            <el-option :label="$t('hotel.star3')" :value="3" />
            <el-option :label="$t('hotel.star4')" :value="4" />
            <el-option :label="$t('hotel.star5')" :value="5" />
          </el-select>
        </el-form-item>
        <el-button type="primary" @click="load(1)">{{ $t('common.query') }}</el-button>
      </el-form>
    </el-card>
    <div class="card-grid" style="margin-top:16px">
      <div class="card" v-for="h in list" :key="h.id" @click="$router.push('/front/hotel/'+h.id)">
        <img class="card-cover" :src="h.cover" />
        <div class="card-body">
          <div class="card-title">{{ h.name }}</div>
          <div class="card-meta">{{ h.city }} · {{ h.star }}{{ $t('common.star') }}</div>
          <div><span class="price">¥{{ h.price }}</span> {{ $t('common.perNight') }} · ⭐ {{ h.rating }}</div>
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
const q = reactive({ keyword: '', city: '', star: null, page: 1, size: 12 })
async function load(p) { q.page = p; const r = await pub.hotelList({...q}); list.value = r.data.records; total.value = r.data.total }
onMounted(() => load(1))
</script>
