<template>
  <div>
    <el-tabs v-model="tab">
      <el-tab-pane :label="$t('qa.myQuestions')" name="questions">
        <el-table :data="questions" stripe>
          <el-table-column prop="title" :label="$t('common.title')" min-width="200">
            <template #default="{row}">
              <a style="color:#409eff;cursor:pointer" @click="$router.push('/front/qa/'+row.id)">{{ row.title }}</a>
            </template>
          </el-table-column>
          <el-table-column prop="city" :label="$t('common.city')" width="80" />
          <el-table-column prop="answerCount" :label="$t('qa.answers')" width="80" />
          <el-table-column prop="viewCount" :label="$t('qa.views')" width="80" />
          <el-table-column :label="$t('qa.accepted')" width="80">
            <template #default="{row}">
              <el-tag v-if="row.acceptedAnswerId" type="success" size="small">✓</el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="时间" width="160">
            <template #default="{row}">{{ formatTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="80">
            <template #default="{row}">
              <el-button type="danger" size="small" text @click="delQuestion(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div style="text-align:center;margin-top:16px">
          <el-pagination layout="prev, pager, next" :total="qTotal" :page-size="10" :current-page="qPage" @current-change="loadQuestions" />
        </div>
      </el-tab-pane>
      <el-tab-pane :label="$t('qa.myAnswers')" name="answers">
        <el-table :data="myAnswers" stripe>
          <el-table-column prop="content" label="回答内容" min-width="300">
            <template #default="{row}">{{ row.content.substring(0, 80) }}{{ row.content.length > 80 ? '...' : '' }}</template>
          </el-table-column>
          <el-table-column :label="$t('qa.accepted')" width="80">
            <template #default="{row}">
              <el-tag v-if="row.isAccepted === 1" type="success" size="small">✓</el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="时间" width="160">
            <template #default="{row}">{{ formatTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="80">
            <template #default="{row}">
              <el-button type="danger" size="small" text @click="delAnswer(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div style="text-align:center;margin-top:16px">
          <el-pagination layout="prev, pager, next" :total="aTotal" :page-size="10" :current-page="aPage" @current-change="loadAnswers" />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { qa } from '../../../api/modules'
import { ElMessage, ElMessageBox } from 'element-plus'

const { t } = useI18n()
const router = useRouter()
const tab = ref('questions')

const questions = ref([])
const qTotal = ref(0)
const qPage = ref(1)

const myAnswers = ref([])
const aTotal = ref(0)
const aPage = ref(1)

async function loadQuestions(p = 1) {
  qPage.value = p
  const r = await qa.myQuestions({ page: p, size: 10 })
  questions.value = r.data.records
  qTotal.value = r.data.total
}

async function loadAnswers(p = 1) {
  aPage.value = p
  const r = await qa.myAnswers({ page: p, size: 10 })
  myAnswers.value = r.data.records
  aTotal.value = r.data.total
}

async function delQuestion(id) {
  await ElMessageBox.confirm('确定删除此问题？', t('common.notice'), { type: 'warning' })
  await qa.deleteQuestion(id)
  ElMessage.success('删除成功')
  loadQuestions(qPage.value)
}

async function delAnswer(id) {
  await ElMessageBox.confirm('确定删除此回答？', t('common.notice'), { type: 'warning' })
  await qa.deleteAnswer(id)
  ElMessage.success('删除成功')
  loadAnswers(aPage.value)
}

function formatTime(t) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 16)
}

onMounted(() => { loadQuestions(); loadAnswers() })
</script>
