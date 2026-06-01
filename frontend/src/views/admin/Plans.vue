<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">路线规划管理</h3>
      <div>
        <el-input v-model="kw" placeholder="标题" style="width:160px" @keyup.enter="load(1)" />
        <el-select v-model="sourceFilter" placeholder="来源" style="width:100px;margin-left:8px" clearable @change="load(1)">
          <el-option label="全部" value="" />
          <el-option label="手动创建" value="MANUAL" />
          <el-option label="AI生成" value="AI" />
        </el-select>
        <el-select v-model="auditFilter" placeholder="审核状态" style="width:120px;margin-left:8px" clearable @change="load(1)">
          <el-option label="全部" value="" />
          <el-option label="待审核" :value="0" />
          <el-option label="已通过" :value="1" />
          <el-option label="已拒绝" :value="2" />
        </el-select>
        <el-button type="primary" @click="load(1)" style="margin-left:8px">查询</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="username" label="用户" width="100" />
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="city" label="城市" width="90" />
      <el-table-column prop="startDate" label="开始" width="110" />
      <el-table-column prop="endDate" label="结束" width="110" />
      <el-table-column prop="budget" label="预算" width="90"><template #default="{row}">¥{{ row.budget }}</template></el-table-column>
      <el-table-column label="来源" width="90">
        <template #default="{row}">
          <el-tag :type="row.source === 'AI' ? 'success' : 'info'" size="small">{{ row.source === 'AI' ? 'AI生成' : '手动' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="审核" width="90">
        <template #default="{row}">
          <el-tag :type="auditTagType(row.auditStatus)" size="small">{{ auditLabel(row.auditStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="80" />
      <el-table-column label="操作" width="200">
        <template #default="{row}">
          <el-button size="small" type="success" @click="audit(row, 1)" :disabled="row.auditStatus === 1">通过</el-button>
          <el-button size="small" type="warning" @click="audit(row, 2)" :disabled="row.auditStatus === 2">拒绝</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="load" style="margin-top:16px" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { admin } from '../../api/modules'
const list = ref([]); const total = ref(0); const page = ref(1); const size = 10
const kw = ref('')
const sourceFilter = ref('')
const auditFilter = ref('')

async function load(p = 1) {
  page.value = p
  const params = { page: p, size, keyword: kw.value }
  if (sourceFilter.value) params.source = sourceFilter.value
  if (auditFilter.value !== '' && auditFilter.value !== null) params.auditStatus = auditFilter.value
  const r = await admin.plan.list(params)
  list.value = r.data.records
  total.value = r.data.total
}

async function audit(row, status) {
  await admin.plan.audit(row.id, status)
  ElMessage.success('操作成功')
  load(page.value)
}

async function remove(row) {
  await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' })
  await admin.plan.remove(row.id)
  ElMessage.success('已删除')
  load(page.value)
}

function auditLabel(s) {
  return ({ 0: '待审核', 1: '已通过', 2: '已拒绝' })[s] || '待审核'
}
function auditTagType(s) {
  return ({ 0: 'warning', 1: 'success', 2: 'danger' })[s] || 'warning'
}

onMounted(() => load(1))
</script>
