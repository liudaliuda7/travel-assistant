<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">消息通知</h3>
      <div>
        <el-select v-model="typeFilter" placeholder="类型" style="width:120px" clearable @change="load(1)">
          <el-option label="全部" value="" />
          <el-option label="订单通知" value="ORDER_STATUS" />
          <el-option label="审核结果" value="ROUTE_AUDIT" />
          <el-option label="房间邀请" value="ROOM_INVITE" />
          <el-option label="评论通知" value="COMMENT_REPLY" />
        </el-select>
        <el-button type="primary" @click="handleMarkAllRead" style="margin-left:8px">全部已读</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column label="状态" width="60" align="center">
        <template #default="{row}">
          <el-badge is-dot :hidden="row.isRead === 1" />
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="140" />
      <el-table-column prop="content" label="内容" min-width="200" show-overflow-tooltip />
      <el-table-column label="类型" width="100" align="center">
        <template #default="{row}">
          <el-tag size="small">{{ typeLabel(row.type) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="时间" width="170" />
      <el-table-column label="操作" width="150" align="center">
        <template #default="{row}">
          <el-button size="small" @click="markRead(row)" :disabled="row.isRead === 1">已读</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size"
      :current-page="page" @current-change="load" style="margin-top:16px;justify-content:center" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { notification } from '../../../api/modules'
import { useNotificationStore } from '../../../store/notification'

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
  ElMessage.success('已全部标为已读')
}

async function remove(row) {
  await notification.remove(row.id)
  if (row.isRead === 0) notifStore.decrementUnread()
  ElMessage.success('已删除')
  load(page.value)
}

function typeLabel(t) {
  return { ORDER_STATUS: '订单', ROUTE_AUDIT: '审核', ROOM_INVITE: '房间', COMMENT_REPLY: '评论' }[t] || t
}

onMounted(() => load(1))
</script>
