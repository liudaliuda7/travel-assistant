<template>
  <div class="page-container">
    <div class="section-title">{{ $t('food.title') }}</div>
    <el-card>
      <el-form inline>
        <el-form-item :label="$t('common.search')"><el-input v-model="q.keyword" clearable @keyup.enter="load(1)" /></el-form-item>
        <el-form-item :label="$t('food.category')">
          <el-select v-model="q.typeId" clearable style="width:160px">
            <el-option v-for="t in types" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('common.city')"><el-input v-model="q.city" clearable /></el-form-item>
        <el-button type="primary" @click="load(1)">{{ $t('common.query') }}</el-button>
      </el-form>
    </el-card>
    <div class="card-grid" style="margin-top:16px">
      <div class="card" v-for="f in list" :key="f.id">
        <img class="card-cover" :src="f.cover" />
        <div class="card-body">
          <div class="card-title">{{ f.name }}</div>
          <div class="card-meta">{{ f.city }} · {{ f.typeName }}</div>
          <div style="margin-top:6px"><span class="price">¥{{ f.price }}</span></div>
          <div class="card-meta" style="margin-top:6px">{{ f.description }}</div>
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
const types = ref([]); const list = ref([]); const total = ref(0)
const q = reactive({ keyword: '', typeId: null, city: '', page: 1, size: 12 })
async function load(p) { q.page = p; const r = await pub.foodList({...q}); list.value = r.data.records; total.value = r.data.total }
onMounted(async () => { types.value = (await pub.foodTypes()).data; load(1) })
</script>
