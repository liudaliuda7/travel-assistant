<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">通知管理</h3>
      <div>
        <el-input v-model="kw" placeholder="搜索标题" style="width:160px" @keyup.enter="load(1)" />
        <el-select v-model="typeFilter" placeholder="类型" style="width:120px;margin-left:8px" clearable @change="load(1)">
          <el-option label="全部" value="" />
          <el-option label="订单通知" value="ORDER_STATUS" />
          <el-option label="审核结果" value="ROUTE_AUDIT" />
          <el-option label="房间通知" value="ROOM_INVITE" />
          <el-option label="评论通知" value="COMMENT_REPLY" />
        </el-select>
        <el-button type="primary" @click="load(1)" style="margin-left:8px">查询</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="username" label="用户" width="100" />
      <el-table-column label="类型" width="110" align="center">
        <template #default="{row}">
          <el-tag size="small">{{ typeLabel(row.type) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="140" />
      <el-table-column prop="content" label="内容" min-width="200" show-overflow-tooltip />
      <el-table-column label="已读" width="60" align="center">
        <template #default="{row}">{{ row.isRead === 1 ? '是' : '否' }}</template>
      </el-table-column>
      <el-table-column prop="createTime" label="时间" width="170" />
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size"
      :current-page="page" @current-change="load" style="margin-top:16px;justify-content:center" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { admin } from '../../api/modules'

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

function typeLabel(t) {
  return { ORDER_STATUS: '订单通知', ROUTE_AUDIT: '审核结果', ROOM_INVITE: '房间通知', COMMENT_REPLY: '评论通知' }[t] || t
}

onMounted(() => load(1))
</script>
