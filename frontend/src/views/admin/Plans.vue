<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">{{ $t('admin.plan.title') }}</h3>
      <div>
        <el-input v-model="kw" :placeholder="$t('common.title')" style="width:160px" @keyup.enter="load(1)" />
        <el-select v-model="sourceFilter" :placeholder="$t('admin.plan.source')" style="width:100px;margin-left:8px" clearable @change="load(1)">
          <el-option :label="$t('common.all')" value="" />
          <el-option :label="$t('admin.plan.sourceManual')" value="MANUAL" />
          <el-option :label="$t('admin.plan.sourceAI')" value="AI" />
        </el-select>
        <el-select v-model="auditFilter" :placeholder="$t('admin.plan.auditStatus')" style="width:120px;margin-left:8px" clearable @change="load(1)">
          <el-option :label="$t('common.all')" value="" />
          <el-option :label="$t('common.status.pendingAudit')" :value="0" />
          <el-option :label="$t('common.status.approved')" :value="1" />
          <el-option :label="$t('common.status.rejected')" :value="2" />
        </el-select>
        <el-button type="primary" @click="load(1)" style="margin-left:8px">{{ $t('common.query') }}</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="username" :label="$t('common.user')" width="100" />
      <el-table-column prop="title" :label="$t('common.title')" />
      <el-table-column prop="city" :label="$t('common.city')" width="90" />
      <el-table-column prop="startDate" :label="$t('common.start')" width="110" />
      <el-table-column prop="endDate" :label="$t('common.end')" width="110" />
      <el-table-column prop="budget" :label="$t('common.budget')" width="90"><template #default="{row}">¥{{ row.budget }}</template></el-table-column>
      <el-table-column :label="$t('admin.plan.source')" width="90">
        <template #default="{row}">
          <el-tag :type="row.source === 'AI' ? 'success' : 'info'" size="small">{{ row.source === 'AI' ? $t('admin.plan.sourceAI') : $t('admin.plan.sourceManual') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="$t('admin.plan.auditStatus')" width="90">
        <template #default="{row}">
          <el-tag :type="auditTagType(row.auditStatus)" size="small">{{ auditLabel(row.auditStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" :label="$t('common.status')" width="80" />
      <el-table-column :label="$t('common.actions')" width="200">
        <template #default="{row}">
          <el-button size="small" type="success" @click="audit(row, 1)" :disabled="row.auditStatus === 1">{{ $t('admin.plan.approveBtn') }}</el-button>
          <el-button size="small" type="warning" @click="audit(row, 2)" :disabled="row.auditStatus === 2">{{ $t('admin.plan.rejectBtn') }}</el-button>
          <el-button size="small" type="danger" @click="remove(row)">{{ $t('common.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="load" style="margin-top:16px" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { admin } from '../../api/modules'

const { t } = useI18n()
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
  ElMessage.success(t('common.operationSuccess'))
  load(page.value)
}

async function remove(row) {
  await ElMessageBox.confirm(t('common.deleteConfirm'), t('common.notice'), { type: 'warning' })
  await admin.plan.remove(row.id)
  ElMessage.success(t('common.deleted'))
  load(page.value)
}

function auditLabel(s) {
  return ({ 0: t('common.status.pendingAudit'), 1: t('common.status.approved'), 2: t('common.status.rejected') })[s] || t('common.status.pendingAudit')
}
function auditTagType(s) {
  return ({ 0: 'warning', 1: 'success', 2: 'danger' })[s] || 'warning'
}

onMounted(() => load(1))
</script>
