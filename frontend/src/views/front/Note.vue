<template>
  <div class="page-container">
    <div class="section-title">{{ $t('note.title') }}</div>
    <el-card>
      <el-form inline style="display:flex;align-items:center;flex-wrap:wrap;gap:8px">
        <el-form-item :label="$t('common.search')" style="margin-bottom:0"><el-input v-model="q.keyword" clearable @keyup.enter="load(1)" /></el-form-item>
        <el-form-item :label="$t('common.city')" style="margin-bottom:0"><el-input v-model="q.city" clearable @keyup.enter="load(1)" /></el-form-item>
        <el-button type="primary" @click="load(1)">{{ $t('common.query') }}</el-button>
        <el-button type="success" @click="goPublish">{{ $t('note.publishBtn') }}</el-button>
      </el-form>
    </el-card>
    <div class="card-grid" style="margin-top:16px">
      <div class="card" v-for="n in list" :key="n.id" @click="$router.push('/front/note/'+n.id)">
        <img class="card-cover" :src="n.cover" @error="e => e.target.src='https://placehold.co/600x400?text=游记'" />
        <div class="card-body">
          <div class="card-title">{{ n.title }}</div>
          <div class="card-meta">{{ n.city }} · {{ n.nickname || n.username || $t('common.tourist') }}</div>
          <div class="card-meta">👍 {{ n.likeCount }} · 👁 {{ n.viewCount }}</div>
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
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { pub } from '../../api/modules'
import { useUserStore } from '../../store/user'
import { ElMessageBox } from 'element-plus'

const { t } = useI18n()
const router = useRouter(); const store = useUserStore()
const list = ref([]); const total = ref(0)
const q = reactive({ keyword: '', city: '', page: 1, size: 12 })
async function load(p) { q.page = p; const r = await pub.noteList({...q}); list.value = r.data.records; total.value = r.data.total }
async function goPublish() {
  if (!store.isLogin) { await ElMessageBox.confirm(t('common.pleaseLogin'), t('common.notice'), { type: 'info' }); router.push('/login'); return }
  router.push('/front/me/notes')
}
onMounted(() => load(1))
</script>
