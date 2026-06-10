<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">{{ $t('admin.notification.title') }}</h3>
      <div>
        <el-input v-model="kw" :placeholder="$t('admin.notification.searchPlaceholder')" style="width:160px" @keyup.enter="load(1)" />
        <el-select v-model="typeFilter" :placeholder="$t('common.type')" style="width:120px;margin-left:8px" clearable @change="load(1)">
          <el-option :label="$t('common.all')" value="" />
          <el-option :label="$t('admin.notification.typeOrder')" value="ORDER_STATUS" />
          <el-option :label="$t('admin.notification.typeAudit')" value="ROUTE_AUDIT" />
          <el-option :label="$t('admin.notification.typeRoom')" value="ROOM_INVITE" />
          <el-option :label="$t('admin.notification.typeComment')" value="COMMENT_REPLY" />
        </el-select>
        <el-button type="primary" @click="load(1)" style="margin-left:8px">{{ $t('common.query') }}</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="username" :label="$t('common.user')" width="100" />
      <el-table-column :label="$t('common.type')" width="110" align="center">
        <template #default="{row}">
          <el-tag size="small">{{ typeLabel(row.type) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="title" :label="$t('common.title')" min-width="140" />
      <el-table-column prop="content" :label="$t('common.content')" min-width="200" show-overflow-tooltip />
      <el-table-column :label="$t('me.notifications.read')" width="60" align="center">
        <template #default="{row}">{{ row.isRead === 1 ? $t('common.yes') : $t('common.no') }}</template>
      </el-table-column>
      <el-table-column prop="createTime" :label="$t('common.time')" width="170" />
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size"
      :current-page="page" @current-change="load" style="margin-top:16px;justify-content:center" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { admin } from '../../api/modules'

const { t } = useI18n()
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const kw = ref('')
const typeFilter = ref('')

async function load(p = 1) {
  page.value = p
  const params = { page: p, size, keyword: kw.value }
  if (typeFilter.value) params.type = typeFilter.value
  const r = await admin.notification.list(params)
  list.value = r.data.records
  total.value = r.data.total
}

function typeLabel(tp) {
  return { ORDER_STATUS: t('admin.notification.typeOrder'), ROUTE_AUDIT: t('admin.notification.typeAudit'), ROOM_INVITE: t('admin.notification.typeRoom'), COMMENT_REPLY: t('admin.notification.typeComment') }[tp] || tp
}

onMounted(() => load(1))
</script>
