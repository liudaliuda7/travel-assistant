<template>
  <div class="page-container">
    <div class="section-title">{{ $t('qa.title') }}</div>
    <el-row :gutter="20">
      <el-col :span="17">
        <el-card>
          <el-form inline style="display:flex;align-items:center;flex-wrap:wrap;gap:8px">
            <el-form-item :label="$t('common.search')" style="margin-bottom:0">
              <el-input v-model="q.keyword" clearable @keyup.enter="load(1)" :placeholder="$t('qa.titlePlaceholder')" />
            </el-form-item>
            <el-form-item :label="$t('common.city')" style="margin-bottom:0">
              <el-input v-model="q.city" clearable @keyup.enter="load(1)" :placeholder="$t('qa.cityPlaceholder')" style="width:120px" />
            </el-form-item>
            <el-button type="primary" @click="load(1)">{{ $t('common.query') }}</el-button>
            <el-button type="success" @click="showAskDialog = true">{{ $t('qa.askQuestion') }}</el-button>
          </el-form>
        </el-card>
        <div v-if="list.length === 0" style="text-align:center;padding:60px;color:#999">{{ $t('qa.noQuestion') }}</div>
        <div v-else style="margin-top:16px">
          <el-card v-for="item in list" :key="item.id" shadow="hover" style="margin-bottom:12px;cursor:pointer" @click="$router.push('/front/qa/'+item.id)">
            <div style="display:flex;justify-content:space-between;align-items:flex-start">
              <div style="flex:1">
                <div style="font-size:16px;font-weight:600;margin-bottom:6px">
                  <el-tag v-if="item.acceptedAnswerId" type="success" size="small" style="margin-right:6px">{{ $t('qa.accepted') }}</el-tag>
                  {{ item.title }}
                </div>
                <div style="color:#666;font-size:13px;margin-bottom:8px" v-if="item.content">{{ item.content.substring(0, 100) }}{{ item.content.length > 100 ? '...' : '' }}</div>
                <div style="display:flex;align-items:center;gap:12px;color:#999;font-size:12px">
                  <span>{{ item.nickname || item.username }}</span>
                  <span v-if="item.city"><el-tag size="small" type="info">{{ item.city }}</el-tag></span>
                  <span>{{ $t('qa.answers') }}: {{ item.answerCount || 0 }}</span>
                  <span>{{ $t('qa.views') }}: {{ item.viewCount || 0 }}</span>
                  <span>{{ formatTime(item.createTime) }}</span>
                </div>
              </div>
            </div>
          </el-card>
        </div>
        <div style="text-align:center;margin:24px 0">
          <el-pagination layout="prev, pager, next" :total="total" :page-size="q.size" :current-page="q.page" @current-change="p => load(p)" />
        </div>
      </el-col>
      <el-col :span="7">
        <el-card>
          <template #header><span style="font-weight:600">🔥 {{ $t('qa.hotList') }}</span></template>
          <div v-for="(h, idx) in hotList" :key="h.id" style="padding:8px 0;border-bottom:1px solid #f0f0f0;cursor:pointer" @click="$router.push('/front/qa/'+h.id)">
            <div style="display:flex;align-items:center;gap:8px">
              <span style="font-weight:700;color:#f56c6c;min-width:20px">{{ idx + 1 }}</span>
              <span style="font-size:13px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">{{ h.title }}</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="showAskDialog" title="" width="600px" :close-on-click-modal="false">
      <template #header><span style="font-size:18px;font-weight:600">{{ $t('qa.askQuestion') }}</span></template>
      <el-form label-position="top">
        <el-form-item :label="$t('common.title')">
          <el-input v-model="form.title" :placeholder="$t('qa.titlePlaceholder')" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item :label="$t('common.content')">
          <el-input v-model="form.content" type="textarea" :rows="5" :placeholder="$t('qa.contentPlaceholder')" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="$t('common.city')">
              <el-input v-model="form.city" :placeholder="$t('qa.cityPlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="标签">
              <el-input v-model="form.tags" :placeholder="$t('qa.tagsPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="showAskDialog = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="submitQuestion" :loading="submitting">{{ $t('common.confirm') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '../../store/user'
import { qa } from '../../api/modules'
import { ElMessage, ElMessageBox } from 'element-plus'

const { t } = useI18n()
const router = useRouter()
const store = useUserStore()

const list = ref([])
const total = ref(0)
const hotList = ref([])
const q = reactive({ keyword: '', city: '', page: 1, size: 10, sort: 'latest' })
const showAskDialog = ref(false)
const submitting = ref(false)
const form = reactive({ title: '', content: '', city: '', tags: '' })

async function load(p) {
  q.page = p
  const r = await qa.list({ ...q })
  list.value = r.data.records
  total.value = r.data.total
}

async function loadHot() {
  const r = await qa.hot({ limit: 10 })
  hotList.value = r.data
}

async function submitQuestion() {
  if (!store.isLogin) {
    await ElMessageBox.confirm(t('common.pleaseLogin'), t('common.notice'), { type: 'info' })
    router.push('/login')
    return
  }
  if (!form.title.trim()) { ElMessage.warning(t('qa.titlePlaceholder')); return }
  submitting.value = true
  try {
    const r = await qa.postQuestion(form)
    ElMessage.success(t('qa.publishSuccess'))
    showAskDialog.value = false
    form.title = ''; form.content = ''; form.city = ''; form.tags = ''
    router.push('/front/qa/' + r.data.id)
  } finally {
    submitting.value = false
  }
}

function formatTime(t) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 16)
}

onMounted(() => { load(1); loadHot() })
</script>
