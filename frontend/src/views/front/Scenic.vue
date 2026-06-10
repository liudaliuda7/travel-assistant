<template>
  <div class="page-container">
    <div class="section-title">{{ $t('scenic.title') }}</div>
    <el-card>
      <el-form inline>
        <el-form-item :label="$t('common.search')">
          <el-input v-model="q.keyword" :placeholder="$t('scenic.namePlaceholder')" clearable style="width:200px" @keyup.enter="load(1)" />
        </el-form-item>
        <el-form-item :label="$t('common.type')">
          <el-select v-model="q.typeId" clearable :placeholder="$t('common.all')" style="width:160px">
            <el-option v-for="t in types" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('common.city')">
          <el-input v-model="q.city" :placeholder="$t('scenic.cityPlaceholder')" clearable style="width:140px" />
        </el-form-item>
        <el-button type="primary" @click="load(1)">{{ $t('common.query') }}</el-button>
        <el-button @click="reset">{{ $t('common.reset') }}</el-button>
      </el-form>
    </el-card>
    <div class="card-grid" style="margin-top:16px">
      <div class="card" v-for="s in list" :key="s.id" @click="$router.push('/front/scenic/'+s.id)">
        <img class="card-cover" :src="s.cover" />
        <div class="card-body">
          <div class="card-title">{{ s.name }}</div>
          <div class="card-meta">{{ s.city }} · {{ s.level }} · {{ s.typeName }}</div>
          <div style="margin-top:6px">
            <span class="price">¥{{ s.ticketPrice }}</span> {{ $t('common.startingFrom') }} ·
            ⭐ {{ stats[s.id]?.avgRating ?? s.rating }} ·
            <span style="color:#999">{{ stats[s.id]?.count ?? 0 }}{{ $t('common.reviews') }}</span>
          </div>
        </div>
      </div>
    </div>
    <div style="text-align:center;margin:24px 0">
      <el-pagination layout="prev, pager, next" :total="total" :page-size="q.size" :current-page="q.page" @current-change="p => load(p)" />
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
