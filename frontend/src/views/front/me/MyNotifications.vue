<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">{{ $t('me.notifications.title') }}</h3>
      <div>
        <el-select v-model="typeFilter" :placeholder="$t('common.type')" style="width:120px" clearable @change="load(1)">
          <el-option :label="$t('common.all')" value="" />
          <el-option :label="$t('me.notifications.typeOrder')" value="ORDER_STATUS" />
          <el-option :label="$t('me.notifications.typeAudit')" value="ROUTE_AUDIT" />
          <el-option :label="$t('me.notifications.typeRoom')" value="ROOM_INVITE" />
          <el-option :label="$t('me.notifications.typeComment')" value="COMMENT_REPLY" />
        </el-select>
        <el-button type="primary" @click="handleMarkAllRead" style="margin-left:8px">{{ $t('me.notifications.markAllRead') }}</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column :label="$t('common.status')" width="60" align="center">
        <template #default="{row}">
          <el-badge is-dot :hidden="row.isRead === 1" />
        </template>
      </el-table-column>
      <el-table-column prop="title" :label="$t('common.title')" min-width="140" />
      <el-table-column prop="content" :label="$t('common.content')" min-width="200" show-overflow-tooltip />
      <el-table-column :label="$t('common.type')" width="100" align="center">
        <template #default="{row}">
          <el-tag size="small">{{ typeLabel(row.type) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" :label="$t('common.time')" width="170" />
      <el-table-column :label="$t('common.actions')" width="150" align="center">
        <template #default="{row}">
          <el-button size="small" @click="markRead(row)" :disabled="row.isRead === 1">{{ $t('me.notifications.read') }}</el-button>
          <el-button size="small" type="danger" @click="remove(row)">{{ $t('common.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size"
      :current-page="page" @current-change="load" style="margin-top:16px;justify-content:center" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { notification } from '../../../api/modules'
import { useNotificationStore } from '../../../store/notification'

const { t } = useI18n()
const notifStore = useNotificationStore()
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const typeFilter = ref('')

async function load(p = 1) {
  page.value = p
  const params = { page: p, size }
  if (typeFilter.value) params.type = typeFilter.value
  const r = await notification.list(params)
  list.value = r.data.records
  total.value = r.data.total
}

async function markRead(row) {
  await notification.markRead(row.id)
  row.isRead = 1
  notifStore.decrementUnread()
}

async function handleMarkAllRead() {
  await notification.markAllRead()
  list.value.forEach(r => r.isRead = 1)
  notifStore.clearUnread()
  ElMessage.success(t('me.notifications.allReadSuccess'))
}

async function remove(row) {
  await notification.remove(row.id)
  if (row.isRead === 0) notifStore.decrementUnread()
  ElMessage.success(t('common.deleteSuccess'))
  load(page.value)
}

function typeLabel(tp) {
  return { ORDER_STATUS: t('me.notifications.label.order'), ROUTE_AUDIT: t('me.notifications.label.audit'), ROOM_INVITE: t('me.notifications.label.room'), COMMENT_REPLY: t('me.notifications.label.comment') }[tp] || tp
}

onMounted(() => load(1))
</script>
