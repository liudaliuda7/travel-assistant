<template>
  <div>
    <div class="page-hero" style="background:linear-gradient(135deg,#4A3A5A 0%,#6B5A8A 100%)">
      <div class="hero-content">
        <div class="hero-title">{{ $t('share.title') }}</div>
        <div class="hero-sub">SHARE · CONNECT · INSPIRE</div>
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
        <el-button type="success" @click="goPublish">{{ $t('share.publishBtn') }}</el-button>
        <el-button text @click="reset">{{ $t('common.reset') }}</el-button>
      </div>
      <div class="card-grid">
        <div class="card" v-for="s in list" :key="s.id" @click="$router.push('/front/share/'+s.id)">
          <img class="card-cover" :src="s.cover" />
          <div class="card-body">
            <div class="card-divider"></div>
            <div class="card-title">{{ s.title }}</div>
            <div class="card-meta">{{ s.city }} · {{ s.nickname || s.username || $t('common.tourist') }}</div>
            <div class="card-meta">👍 <span v-count-up="s.likeCount">{{ s.likeCount }}</span> · 👁 <span v-count-up="s.viewCount">{{ s.viewCount }}</span></div>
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
async function load(p) { q.page = p; const r = await pub.shareList({...q}); list.value = r.data.records; total.value = r.data.total }
function reset() { q.keyword = ''; q.city = ''; load(1) }
async function goPublish() {
  if (!store.isLogin) { await ElMessageBox.confirm(t('common.pleaseLogin'), t('common.notice'), { type: 'info' }); router.push('/login'); return }
  router.push('/front/me/shares')
}
onMounted(() => load(1))
</script>
