<template>
  <div class="page-container" style="max-width:900px;margin:0 auto">
    <el-page-header @back="$router.push('/front/qa')" style="margin-bottom:20px">
      <template #content><span style="font-size:14px">{{ $t('qa.title') }}</span></template>
    </el-page-header>

    <el-card v-if="question" style="margin-bottom:20px">
      <div style="font-size:20px;font-weight:700;margin-bottom:12px">
        <el-tag v-if="question.acceptedAnswerId" type="success" size="small" style="margin-right:8px">{{ $t('qa.accepted') }}</el-tag>
        {{ question.title }}
      </div>
      <div style="color:#666;line-height:1.8;margin-bottom:12px;white-space:pre-wrap">{{ question.content }}</div>
      <div style="display:flex;align-items:center;gap:12px;color:#999;font-size:13px">
        <span>{{ question.nickname || question.username }}</span>
        <el-tag v-if="question.city" size="small" type="info">{{ question.city }}</el-tag>
        <span v-if="question.tags">{{ question.tags }}</span>
        <span>{{ $t('qa.views') }}: {{ question.viewCount }}</span>
        <span>{{ formatTime(question.createTime) }}</span>
      </div>
    </el-card>

    <div style="margin-bottom:16px;font-size:16px;font-weight:600">
      {{ $t('qa.answers') }} ({{ answers.length }})
    </div>

    <el-card v-for="a in answers" :key="a.id" style="margin-bottom:12px" :class="{'accepted-answer': a.isAccepted === 1}">
      <div style="display:flex;align-items:flex-start;gap:12px">
        <div style="flex:1">
          <div style="display:flex;align-items:center;gap:8px;margin-bottom:8px">
            <el-tag v-if="a.isAi === 1" type="warning" size="small">🤖 {{ $t('qa.aiAnswer') }}</el-tag>
            <el-tag v-if="a.isAccepted === 1" type="success" size="small">✓ {{ $t('qa.accepted') }}</el-tag>
            <span style="font-weight:600;font-size:14px">{{ a.nickname || a.username || 'AI助手' }}</span>
            <span style="color:#999;font-size:12px">{{ formatTime(a.createTime) }}</span>
          </div>
          <div style="line-height:1.8;white-space:pre-wrap;color:#333">{{ a.content }}</div>
          <div style="margin-top:10px;display:flex;align-items:center;gap:12px">
            <el-button
              v-if="canAccept && a.isAi !== 1 && !question.acceptedAnswerId"
              type="success" size="small" @click="acceptAnswer(a.id)">
              {{ $t('qa.acceptBtn') }}
            </el-button>
          </div>
        </div>
      </div>
    </el-card>

    <el-card v-if="store.isLogin" style="margin-top:20px">
      <div style="font-size:15px;font-weight:600;margin-bottom:12px">{{ $t('qa.postAnswer') }}</div>
      <el-input v-model="answerContent" type="textarea" :rows="4" :placeholder="$t('qa.answerPlaceholder')" />
      <div style="margin-top:12px;text-align:right">
        <el-button type="primary" @click="submitAnswer" :loading="submitting">{{ $t('qa.postAnswer') }}</el-button>
      </div>
    </el-card>
    <el-card v-else style="margin-top:20px;text-align:center;padding:20px">
      <el-button type="primary" @click="$router.push('/login')">{{ $t('common.login') }}</el-button>
      <span style="margin-left:8px;color:#999">登录后即可回答问题</span>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '../../store/user'
import { qa } from '../../api/modules'
import { ElMessage, ElMessageBox } from 'element-plus'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const store = useUserStore()

const question = ref(null)
const answers = ref([])
const answerContent = ref('')
const submitting = ref(false)

const canAccept = computed(() => {
  return store.isLogin && question.value && store.user?.id === question.value.userId
})

async function loadDetail() {
  const r = await qa.detail(route.params.id)
  question.value = r.data.question
  answers.value = r.data.answers
}

async function submitAnswer() {
  if (!answerContent.value.trim()) { ElMessage.warning(t('qa.answerPlaceholder')); return }
  submitting.value = true
  try {
    await qa.postAnswer({ questionId: question.value.id, content: answerContent.value })
    ElMessage.success(t('qa.answerSuccess'))
    answerContent.value = ''
    await loadDetail()
  } finally {
    submitting.value = false
  }
}

async function acceptAnswer(answerId) {
  try {
    await ElMessageBox.confirm(t('qa.acceptConfirm'), t('common.notice'), { type: 'info' })
    await qa.accept(answerId, { questionId: question.value.id })
    ElMessage.success(t('qa.acceptSuccess'))
    await loadDetail()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '操作失败')
  }
}

function formatTime(t) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 16)
}

onMounted(loadDetail)
</script>

<style scoped>
.accepted-answer {
  border-left: 3px solid #67c23a;
}
</style>
