<template>
  <div class="page-container">
    <div class="section-title">{{ $t('news.title') }}</div>
    <el-card>
      <el-input v-model="kw" :placeholder="$t('news.searchPlaceholder')" style="width:300px" @keyup.enter="load(1)">
        <template #append><el-button @click="load(1)">{{ $t('common.search') }}</el-button></template>
      </el-input>
    </el-card>
    <el-card style="margin-top:16px">
      <div v-for="n in list" :key="n.id" style="padding:12px 0;border-bottom:1px dashed #eee;cursor:pointer" @click="$router.push('/front/news/'+n.id)">
        <div style="display:flex;gap:16px">
          <img :src="n.cover" style="width:160px;height:100px;object-fit:cover;border-radius:4px" />
          <div style="flex:1">
            <div style="font-size:16px;font-weight:600">{{ n.title }}</div>
            <div style="color:#666;font-size:13px;margin-top:6px">{{ n.summary }}</div>
            <div style="color:#999;font-size:12px;margin-top:8px">{{ n.author }} · 👁 {{ n.viewCount }}</div>
          </div>
        </div>
      </div>
    </el-card>
    <div style="text-align:center;margin:24px 0">
      <el-pagination layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { pub } from '../../api/modules'
const list = ref([]); const total = ref(0); const page = ref(1); const size = 10; const kw = ref('')
async function load(p) { page.value = p; const r = await pub.newsList({ page: p, size, keyword: kw.value }); list.value = r.data.records; total.value = r.data.total }
onMounted(() => load(1))
</script>
