<template>
  <div>
    <el-card style="margin-bottom:16px">
      <div style="display:flex;align-items:center;justify-content:space-between">
        <div style="font-size:18px;font-weight:600">问答管理</div>
        <div style="display:flex;align-items:center;gap:16px">
          <span>AI自动回答：</span>
          <el-switch v-model="aiEnabled" @change="toggleAi" active-text="开启" inactive-text="关闭" />
        </div>
      </div>
    </el-card>

    <el-tabs v-model="tab">
      <el-tab-pane label="问题审核" name="list">
        <el-card>
          <el-form inline style="margin-bottom:16px">
            <el-form-item label="关键词">
              <el-input v-model="q.keyword" clearable @keyup.enter="load(1)" placeholder="搜索标题/内容" />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="q.status" clearable placeholder="全部" style="width:120px">
                <el-option label="待审核" :value="0" />
                <el-option label="正常" :value="1" />
                <el-option label="已关闭" :value="2" />
              </el-select>
            </el-form-item>
            <el-button type="primary" @click="load(1)">查询</el-button>
          </el-form>
          <el-table :data="list" stripe>
            <el-table-column prop="title" label="标题" min-width="200">
              <template #default="{row}">
                <span style="cursor:pointer;color:#409eff" @click="$router.push('/front/qa/'+row.id)">{{ row.title }}</span>
              </template>
            </el-table-column>
            <el-table-column label="提问者" width="100">
              <template #default="{row}">{{ row.nickname || row.username }}</template>
            </el-table-column>
            <el-table-column prop="city" label="城市" width="80" />
            <el-table-column prop="answerCount" label="回答" width="60" />
            <el-table-column prop="viewCount" label="浏览" width="60" />
            <el-table-column label="状态" width="80">
              <template #default="{row}">
                <el-tag :type="row.status === 1 ? 'success' : row.status === 0 ? 'warning' : 'danger'" size="small">
                  {{ row.status === 1 ? '正常' : row.status === 0 ? '待审核' : '已关闭' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="时间" width="160">
              <template #default="{row}">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="180">
              <template #default="{row}">
                <el-button v-if="row.status === 0" type="success" size="small" text @click="audit(row.id, 1)">通过</el-button>
                <el-button v-if="row.status === 1" type="warning" size="small" text @click="audit(row.id, 2)">关闭</el-button>
                <el-button v-if="row.status === 2" type="primary" size="small" text @click="audit(row.id, 1)">恢复</el-button>
                <el-button type="danger" size="small" text @click="remove(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div style="text-align:center;margin-top:16px">
            <el-pagination layout="prev, pager, next" :total="total" :page-size="q.size" :current-page="q.page" @current-change="load" />
          </div>
        </el-card>
      </el-tab-pane>
      <el-tab-pane label="热门排行" name="hot">
        <el-card>
          <el-table :data="hotList" stripe>
            <el-table-column label="排名" width="60">
              <template #default="{$index}">
                <span :style="{color: $index < 3 ? '#f56c6c' : '#666', fontWeight: $index < 3 ? '700' : '400'}">{{ $index + 1 }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="title" label="标题" min-width="200">
              <template #default="{row}">
                <span style="cursor:pointer;color:#409eff" @click="$router.push('/front/qa/'+row.id)">{{ row.title }}</span>
              </template>
            </el-table-column>
            <el-table-column label="提问者" width="100">
              <template #default="{row}">{{ row.nickname || row.username }}</template>
            </el-table-column>
            <el-table-column prop="city" label="城市" width="80" />
            <el-table-column prop="answerCount" label="回答" width="60" />
            <el-table-column prop="viewCount" label="浏览" width="80" />
          </el-table>
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { admin } from '../../api/modules'
import { ElMessage, ElMessageBox } from 'element-plus'

const tab = ref('list')
const list = ref([])
const total = ref(0)
const q = reactive({ keyword: '', status: null, page: 1, size: 10 })
const hotList = ref([])
const aiEnabled = ref(true)

async function load(p = 1) {
  q.page = p
  const params = { page: q.page, size: q.size }
  if (q.keyword) params.keyword = q.keyword
  if (q.status !== null && q.status !== '') params.status = q.status
  const r = await admin.qa.list(params)
  list.value = r.data.records
  total.value = r.data.total
}

async function loadHot() {
  const r = await admin.qa.hot({ limit: 20 })
  hotList.value = r.data
}

async function loadAiSwitch() {
  const r = await admin.qa.getAiSwitch()
  aiEnabled.value = r.data.enabled
}

async function toggleAi(val) {
  await admin.qa.setAiSwitch(val)
  ElMessage.success('AI回答已' + (val ? '开启' : '关闭'))
}

async function audit(id, status) {
  await admin.qa.audit(id, status)
  ElMessage.success('操作成功')
  load(q.page)
}

async function remove(id) {
  await ElMessageBox.confirm('确定删除此问题？', '提示', { type: 'warning' })
  await admin.qa.remove(id)
  ElMessage.success('删除成功')
  load(q.page)
}

function formatTime(t) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 16)
}

onMounted(() => { load(); loadHot(); loadAiSwitch() })
</script>
