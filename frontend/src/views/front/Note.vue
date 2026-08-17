<template>
  <div>
    <div class="page-hero" style="background:linear-gradient(135deg,#2B5E6E 0%,#3E8A86 60%,#63A69E 100%)">
      <div class="hero-content">
        <div class="hero-title">{{ $t('note.title') }}</div>
        <div class="hero-sub">TRAVEL · MEMOIR · STORIES</div>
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
        <el-button type="success" @click="goPublish">{{ $t('note.publishBtn') }}</el-button>
        <el-button text @click="reset">{{ $t('common.reset') }}</el-button>
      </div>
      <div class="card-grid">
        <div class="card" v-for="n in list" :key="n.id" @click="$router.push('/front/note/'+n.id)">
          <img class="card-cover" :src="n.cover" @error="e => e.target.src='https://placehold.co/600x400?text=游记'" />
          <div class="card-body">
            <div class="card-divider"></div>
            <div class="card-title">{{ n.title }}</div>
            <div class="card-meta">{{ n.city }} · {{ n.nickname || n.username || $t('common.tourist') }}</div>
            <div class="card-meta">👍 <span v-count-up="n.likeCount">{{ n.likeCount }}</span> · 👁 <span v-count-up="n.viewCount">{{ n.viewCount }}</span></div>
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
function reset() { q.keyword = ''; q.city = ''; load(1) }
async function goPublish() {
  if (!store.isLogin) { await ElMessageBox.confirm(t('common.pleaseLogin'), t('common.notice'), { type: 'info' }); router.push('/login'); return }
  router.push('/front/me/notes')
}
onMounted(() => load(1))
</script>
