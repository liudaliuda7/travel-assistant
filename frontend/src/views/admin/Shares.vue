<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">{{ $t('admin.share.title') }}</h3>
      <div>
        <el-input v-model="kw" :placeholder="$t('common.title')" style="width:180px" @keyup.enter="load(1)" />
        <el-select v-model="auditStatus" clearable :placeholder="$t('admin.share.auditStatus')" style="width:140px">
          <el-option :label="$t('common.status.approved')" :value="1" />
          <el-option :label="$t('common.status.pendingAudit')" :value="0" />
        </el-select>
        <el-button type="primary" @click="load(1)">{{ $t('common.query') }}</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="title" :label="$t('common.title')" />
      <el-table-column prop="city" :label="$t('common.city')" width="100" />
      <el-table-column :label="$t('admin.share.author')" width="120">
        <template #default="{row}">{{ row.nickname || row.username }}</template>
      </el-table-column>
      <el-table-column prop="likeCount" :label="$t('common.likes')" width="70" />
      <el-table-column prop="viewCount" :label="$t('common.views')" width="80" />
      <el-table-column :label="$t('admin.share.auditStatus')" width="100">
        <template #default="{row}">
          <el-tag :type="row.auditStatus===1?'success':'warning'">{{ row.auditStatus===1?$t('admin.share.approved'):$t('admin.share.pending') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="$t('common.actions')" width="220">
        <template #default="{row}">
          <el-button v-if="row.auditStatus !== 1" size="small" type="success" @click="audit(row, 1)">{{ $t('admin.share.approveBtn') }}</el-button>
          <el-button v-else size="small" @click="audit(row, 0)">{{ $t('admin.share.offlineBtn') }}</el-button>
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
const kw = ref(''); const auditStatus = ref(null)
async function load(p = 1) { page.value = p; const r = await admin.share.list({ page: p, size, keyword: kw.value, auditStatus: auditStatus.value }); list.value = r.data.records; total.value = r.data.total }
async function audit(row, st) { await admin.share.audit(row.id, st); ElMessage.success(t('common.operated')); load(page.value) }
async function remove(row) { await ElMessageBox.confirm(t('common.deleteConfirm'), t('common.notice'), { type: 'warning' }); await admin.share.remove(row.id); ElMessage.success(t('common.deleted')); load(page.value) }
onMounted(() => load(1))
</script>
